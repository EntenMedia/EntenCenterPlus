package de.entencenter.core.network.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ergebnis der VPN-Erkennung.
 *
 * @property isActive Ob aktuell eine VPN-Verbindung aktiv ist.
 * @property interfaceName Name des VPN-Interfaces (z. B. tun0), falls erkennbar.
 * @property environment Aktuelle Netzwerkumgebung.
 * @property warning Optionaler Warntext, z. B. bei SMB ohne VPN über das Internet.
 */
data class VpnInfo(
    val isActive: Boolean,
    val interfaceName: String? = null,
    val environment: NetworkEnvironment = NetworkEnvironment.UNKNOWN,
    val warning: String? = null
)

/**
 * Umgebung, in der sich das Gerät befindet.
 */
enum class NetworkEnvironment {
    HOME_WIFI,
    REMOTE_WIFI,
    MOBILE_DATA,
    VPN,
    ETHERNET,
    UNKNOWN
}

/**
 * Erkennt aktive VPN-Verbindungen und warnt vor unsicherem SMB-Zugriff über das Internet.
 *
 * Die Klasse nutzt [ConnectivityManager] sowie [NetworkInterface], um VPN-Interfaces
 * (tun, tap, ppp, ipsec usw.) zu identifizieren. Sie speichert keine Zugangsdaten und führt
 * keine Netzwerkaufrufe durch, außer der optionalen DNS-Auflösung für Warnungen.
 */
class VpnDetector private constructor(
    private val context: Context,
    private val connectivityManager: ConnectivityManager,
    private val wifiManager: WifiManager?
) {

    private val _vpnInfo = MutableStateFlow(VpnInfo(isActive = false))
    val vpnInfo: StateFlow<VpnInfo> = _vpnInfo.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            scope.launch { updateVpnInfo() }
        }

        override fun onLost(network: Network) {
            super.onLost(network)
            scope.launch { updateVpnInfo() }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            super.onCapabilitiesChanged(network, networkCapabilities)
            scope.launch { updateVpnInfo() }
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
        scope.launch { updateVpnInfo() }
    }

    /**
     * Gibt zurück, ob aktuell eine VPN-Verbindung aktiv ist.
     */
    fun isVpnActive(): Boolean = _vpnInfo.value.isActive

    /**
     * Gibt detaillierte Informationen zur aktuellen VPN- und Netzwerksituation zurück.
     */
    fun getVpnInfo(): VpnInfo = _vpnInfo.value

    /**
     * Prüft, ob eine SMB-Verbindung zu [host] über das Internet läuft und ob eine Warnung
     * ausgegeben werden sollte.
     *
     * @param host Hostname oder IP-Adresse des NAS.
     * @param requireVpn Wenn true, wird bei fehlendem VPN eine [VpnWarning.Warning] zurückgegeben.
     */
    suspend fun checkSmbSecurity(host: String, requireVpn: Boolean = true): VpnWarning = withContext(Dispatchers.IO) {
        val info = getVpnInfo()
        val addresses = resolveAddresses(host)
        val hasPublicAddress = addresses.any { isPublicIp(it) }
        val vpnActive = info.isActive

        when {
            addresses.isEmpty() -> VpnWarning.Info("Host konnte nicht aufgelöst werden: $host")
            !hasPublicAddress -> VpnWarning.Safe("Lokale Adresse, kein Internet-SMB")
            vpnActive -> VpnWarning.Safe("VPN aktiv, Verbindung geschützt")
            requireVpn -> VpnWarning.Warning(
                message =
                    "SMB-Zugriff über das Internet ohne VPN ist unsicher. " +
                    "Bitte verwenden Sie VPN, MyFRITZ! oder eine HTTPS-Server-Schnittstelle mit TLS.",
                host = host,
                addresses = addresses.mapNotNull { it.hostAddress }
            )
            else -> VpnWarning.Info("SMB über das Internet ohne VPN")
        }
    }

    /**
     * Schließt die registrierten Callbacks. Sollte bei Zerstörung des Hosts aufgerufen werden.
     */
    fun close() {
        scope.cancel()
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: IllegalArgumentException) {
            // Callback war bereits abgemeldet
        }
        Companion.releaseInstance()
    }

    private fun updateVpnInfo() {
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val isVpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true ||
            isVpnInterfacePresent()

        val environment = when {
            isVpn -> NetworkEnvironment.VPN
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> {
                val isWifiTransport = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    capabilities.transportInfo.any { it is WifiInfo }
                } else {
                    true
                }
                if (isWifiTransport) {
                    val localAddresses = localInterfaceAddresses()
                    val hasPrivate = localAddresses.any { isPrivateIp(it) }
                    if (hasPrivate) NetworkEnvironment.HOME_WIFI
                    else NetworkEnvironment.REMOTE_WIFI
                } else {
                    NetworkEnvironment.UNKNOWN
                }
            }
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true ->
                NetworkEnvironment.MOBILE_DATA
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true ->
                NetworkEnvironment.ETHERNET
            else -> NetworkEnvironment.UNKNOWN
        }

        val warning = if (isVpn) null else "Keine VPN-Verbindung aktiv"
        _vpnInfo.value = VpnInfo(
            isActive = isVpn,
            interfaceName = findVpnInterfaceName(),
            environment = environment,
            warning = warning
        )
    }

    private fun networkInterfaces(): List<NetworkInterface> {
        return try {
            val enumeration = NetworkInterface.getNetworkInterfaces()
            val result = mutableListOf<NetworkInterface>()
            while (enumeration?.hasMoreElements() == true) {
                result.add(enumeration.nextElement())
            }
            result
        } catch (e: SocketException) {
            emptyList()
        }
    }

    private fun isVpnInterfacePresent(): Boolean {
        return networkInterfaces().any { iface ->
            val name = iface.name.lowercase()
            iface.isUp &&
                (name.startsWith("tun") ||
                    name.startsWith("tap") ||
                    name.startsWith("ppp") ||
                    name.startsWith("ipsec") ||
                    name.startsWith("wg") ||
                    name.contains("vpn"))
        }
    }

    private fun findVpnInterfaceName(): String? {
        return networkInterfaces().firstOrNull { iface ->
            val name = iface.name.lowercase()
            iface.isUp &&
                (name.startsWith("tun") ||
                    name.startsWith("tap") ||
                    name.startsWith("ppp") ||
                    name.startsWith("ipsec") ||
                    name.startsWith("wg") ||
                    name.contains("vpn"))
        }?.name
    }

    private fun resolveAddresses(host: String): List<InetAddress> {
        return try {
            java.net.InetAddress.getAllByName(host).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun localInterfaceAddresses(): List<InetAddress> {
        val addresses = mutableListOf<InetAddress>()
        networkInterfaces().forEach { iface ->
            iface.interfaceAddresses.forEach { ia ->
                addresses.add(ia.address)
            }
        }
        return addresses
    }

    private fun isPrivateIp(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            return when {
                b0 == 10 -> true
                b0 == 172 && b1 in 16..31 -> true
                b0 == 192 && b1 == 168 -> true
                else -> false
            }
        }
        if (bytes.size == 16) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            return b0 == 0xFC ||
                b0 == 0xFD ||
                (b0 == 0xFE && (b1 and 0xF0) == 0x80)
        }
        return false
    }

    private fun isPublicIp(address: InetAddress): Boolean {
        return !isPrivateIp(address) &&
            !address.isLoopbackAddress &&
            !address.isLinkLocalAddress
    }

    companion object {
        @Volatile private var instance: VpnDetector? = null

        fun getInstance(context: Context): VpnDetector {
            return instance ?: synchronized(this) {
                instance ?: VpnDetector(
                    context.applicationContext,
                    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager,
                    context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ).also { instance = it }
            }
        }

        fun releaseInstance() {
            instance = null
        }
    }
}

/**
 * Ergebnis der Sicherheitsprüfung für SMB-Verbindungen.
 */
sealed class VpnWarning {
    data class Safe(val reason: String) : VpnWarning()
    data class Info(val message: String) : VpnWarning()
    data class Warning(
        val message: String,
        val host: String,
        val addresses: List<String>
    ) : VpnWarning()
}
