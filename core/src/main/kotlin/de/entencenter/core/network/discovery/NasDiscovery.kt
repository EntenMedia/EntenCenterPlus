package de.entencenter.core.network.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import androidx.annotation.WorkerThread
import de.entencenter.core.network.discovery.MdnsScanner
import de.entencenter.core.network.discovery.SsdpDevice
import de.entencenter.core.network.model.NetworkInfo
import de.entencenter.core.network.nas.NasDevice
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.core.network.nas.NasResult
import de.entencenter.core.network.vpn.VpnDetector
import de.entencenter.core.network.wol.WakeOnLan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Orchestriert die automatische NAS-Geräteerkennung über mDNS, SSDP und Port-Scan
 * und fasst die Ergebnisse zu [NasDevice]-Objekten zusammen.
 */
class NasDiscovery @Inject constructor(
    private val context: Context,
    private val mdnsScanner: MdnsScanner,
    private val ssdpScanner: SsdpScanner,
    private val portScanner: PortScanner,
    private val vpnDetector: VpnDetector
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeDiscoveryJob = MutableStateFlow<Job?>(null)
    private val discoveredDevicesState = MutableStateFlow<List<NasDevice>>(emptyList())
    private val networkInfoState = MutableStateFlow<NetworkInfo>(NetworkInfo.offline())
    private val vpnActiveState = MutableStateFlow<Boolean>(false)

    val discoveredDevices: StateFlow<List<NasDevice>> = discoveredDevicesState
    val networkInfo: StateFlow<NetworkInfo> = networkInfoState
    val isVpnActive: StateFlow<Boolean> = vpnActiveState

    /**
     * Führt einen einmaligen Entdeckungslauf durch und liefert das Ergebnis als Flow.
     */
    fun discoverDevices(timeout: Duration = 10.seconds): Flow<NasResult<List<NasDevice>>> = flow {
        emit(discoverDevicesOnce(timeout))
    }.flowOn(Dispatchers.Default)

    /**
     * Führt einen synchronen Entdeckungslauf durch und gibt das kombinierte Ergebnis zurück.
     */
    @WorkerThread
    suspend fun discoverDevicesOnce(timeout: Duration = 10.seconds): NasResult<List<NasDevice>> =
        withContext(Dispatchers.Default) {
            try {
                updateNetworkInfo()
                updateVpnActive()

                val hosts = ConcurrentHashMap<String, DiscoveredHost>()

                // 1. mDNS – alle Ergebnisse einsammeln und NasDevice in DiscoveredHost überführen
                mdnsScanner.scan(timeout.inWholeMilliseconds).collect { result ->
                    if (result is NasResult.Success) {
                        val device = result.data
                        val ip = device.ipAddresses.firstOrNull() ?: return@collect
                        val host = DiscoveredHost(
                            ip = ip,
                            hostname = device.name,
                            manufacturer = device.manufacturer,
                            macAddress = device.macAddress,
                            openPorts = device.ports.values.toSet(),
                            suggestedProtocols = device.ports.keys.toSet(),
                            source = "mDNS"
                        )
                        hosts[host.ip] = mergeHost(hosts[host.ip], host)
                    }
                }

                // 2. SSDP / UPnP
                val ssdpDevices = ssdpScanner.scan(timeout.inWholeMilliseconds.toInt())
                for (device in ssdpDevices) {
                    val host = toDiscoveredHost(device)
                    hosts[host.ip] = mergeHost(hosts[host.ip], host)
                }

                // 3. Port-Scan über alle bisher gefundenen IPs
                val knownIps = hosts.keys.filter { it.isNotEmpty() }.toList()
                val ports = portScanner.scan(knownIps, timeout.inWholeMilliseconds.toInt())
                if (ports is NasResult.Success) {
                    for (host in ports.data) {
                        hosts[host.ip] = mergeHost(hosts[host.ip], host)
                    }
                }

                val devices = hosts.values.map { it.toNasDevice() }.sortedBy { it.name }
                discoveredDevicesState.value = devices
                NasResult.Success(devices)
            } catch (e: Exception) {
                NasResult.Failure(
                    NasException("NAS-Entdeckung fehlgeschlagen", NasException.ErrorCode.UNKNOWN, e)
                )
            }
        }

    /**
     * Startet die periodische Entdeckung im Hintergrund.
     */
    fun startDiscovery(interval: Duration = 5.minutes) {
        stopDiscovery()
        val job = scope.launch {
            while (isActive) {
                try {
                    val result = discoverDevicesOnce(10.seconds)
                    if (result is NasResult.Success) {
                        discoveredDevicesState.value = result.data
                    }
                } catch (e: Exception) {
                    // Weiter im nächsten Intervall
                }
                delay(interval)
            }
        }
        activeDiscoveryJob.value = job
    }

    /**
     * Stoppt die periodische Entdeckung.
     */
    fun stopDiscovery() {
        activeDiscoveryJob.value?.cancel()
        activeDiscoveryJob.value = null
    }

    /**
     * Sendet ein Wake-on-LAN Magic Packet an das angegebene Gerät.
     */
    suspend fun wakeOnLan(device: NasDevice): NasResult<Unit> =
        withContext(Dispatchers.Default) {
            val mac = device.macAddress
                ?: return@withContext NasResult.Failure(
                    NasException("Keine MAC-Adresse für Wake-on-LAN verfügbar", NasException.ErrorCode.INVALID_FORMAT)
                )
            try {
                WakeOnLan.sendMagicPacket(mac)
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Failure(
                    NasException("Wake-on-LAN konnte nicht gesendet werden", NasException.ErrorCode.NETWORK, e)
                )
            }
        }

    private suspend fun updateNetworkInfo() {
        networkInfoState.value = detectNetworkInfo()
    }

    private suspend fun updateVpnActive() {
        vpnActiveState.value = vpnDetector.isVpnActive()
    }

    private suspend fun detectNetworkInfo(): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        if (activeNetwork == null) {
            return NetworkInfo.offline()
        }
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkInfo.offline()
        val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = wifiManager.connectionInfo
        val ssid = wifiInfo?.ssid
        val isHome = ssid != null && ssid.isNotEmpty() && ssid != "<unknown ssid>"
        return NetworkInfo(
            isConnected = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
            isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            ssid = ssid,
            isHomeNetwork = isHome,
            isVpn = vpnDetector.isVpnActive()
        )
    }

    private fun DiscoveredHost.toNasDevice(): NasDevice {
        val id = "nas-${ip.hashCode().toString()}-${hostname?.hashCode() ?: 0}"
        val name = hostname ?: manufacturer ?: "NAS ($ip)"
        val portMap = openPorts
            .mapNotNull { port -> NasProtocol.forPort(port) to port }
            .groupBy { it.first }
            .mapValues { (_, pairs) -> pairs.map { it.second }.minOrNull() ?: 0 }
        return NasDevice(
            id = id,
            name = name,
            manufacturer = manufacturer,
            ipAddresses = listOf(ip),
            ports = portMap,
            authMethods = emptyList(),
            lastSeen = System.currentTimeMillis(),
            isReachable = true,
            macAddress = macAddress
        )
    }

    private fun mergeHost(existing: DiscoveredHost?, other: DiscoveredHost): DiscoveredHost {
        if (existing == null) return other
        return DiscoveredHost(
            ip = existing.ip,
            hostname = existing.hostname ?: other.hostname,
            manufacturer = existing.manufacturer ?: other.manufacturer,
            macAddress = existing.macAddress ?: other.macAddress,
            openPorts = existing.openPorts + other.openPorts,
            suggestedProtocols = existing.suggestedProtocols + other.suggestedProtocols,
            source = (listOf(existing.source, other.source)).distinct().joinToString(", ")
        )
    }

    private fun toDiscoveredHost(device: SsdpDevice): DiscoveredHost {
        return DiscoveredHost(
            ip = device.ipAddress,
            hostname = device.friendlyName,
            manufacturer = device.manufacturer,
            macAddress = device.macAddress,
            openPorts = device.openPorts,
            suggestedProtocols = device.suggestedProtocols,
            source = "SSDP"
        )
    }

    companion object {
        private const val DEFAULT_TIMEOUT_SECONDS = 10
        private const val DEFAULT_INTERVAL_MINUTES = 5
    }
}

data class DiscoveredHost(
    val ip: String,
    val hostname: String?,
    val manufacturer: String?,
    val macAddress: String?,
    val openPorts: Set<Int>,
    val suggestedProtocols: Set<NasProtocol>,
    val source: String
)
