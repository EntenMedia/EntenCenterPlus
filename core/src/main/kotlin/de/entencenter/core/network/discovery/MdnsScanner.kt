package de.entencenter.core.network.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import de.entencenter.core.network.nas.NasDevice
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.core.network.nas.NasResult
import java.net.InetAddress
import kotlin.text.Charsets

class MdnsScanner private constructor(
    private val context: Context,
    private val nsdManager: NsdManager
) {

    companion object {
        private const val TAG = "MdnsScanner"

        fun create(context: Context): MdnsScanner {
            val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            return MdnsScanner(context, nsdManager)
        }

        val NAS_SERVICE_TYPES = listOf(
            "_smb._tcp.",
            "_afpovertcp._tcp.",
            "_nfs._tcp.",
            "_ftp._tcp.",
            "_webdav._tcp.",
            "_synology._tcp.",
            "_qnap._tcp.",
            "_truenas._tcp.",
            "_fritzbox._tcp.",
            "_upnp._tcp.",
            "_dlna._tcp."
        )
    }

    private val resolveMutex = Mutex()

    fun scan(timeoutMs: Long = 10000): Flow<NasResult<NasDevice>> = callbackFlow {
        val lock = Any()
        val emitted = mutableSetOf<String>()
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()

        fun enqueueDevice(serviceInfo: NsdServiceInfo, host: InetAddress) {
            val hostAddress = host.hostAddress ?: return
            val id = "${serviceInfo.serviceType}:${serviceInfo.serviceName}"
            synchronized(lock) {
                if (emitted.contains(id)) return
                emitted.add(id)
            }

            val protocols = parseProtocols(serviceInfo.serviceType)
            val authMethods = parseAuthMethods(serviceInfo.attributes)
            val manufacturer = extractManufacturer(serviceInfo.serviceName, serviceInfo.attributes)
            val model = serviceInfo.attributes["model"]?.toString(Charsets.UTF_8)
                ?: serviceInfo.attributes["modelname"]?.toString(Charsets.UTF_8)
                ?: ""

            val device = NasDevice(
                id = id,
                name = serviceInfo.serviceName,
                ipAddresses = listOf(hostAddress),
                ports = protocols.associateWith { serviceInfo.port },
                protocols = protocols,
                isReachable = false,
                macAddress = null,
                manufacturer = manufacturer,
                model = model,
                authMethods = authMethods,
                lastSeen = System.currentTimeMillis()
            )

            trySend(NasResult.Success(device))
        }

        for (serviceType in NAS_SERVICE_TYPES) {
            try {
                val discoveryListener = object : NsdManager.DiscoveryListener {
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                        Log.e(TAG, "mDNS Discovery failed for $serviceType: $errorCode")
                    }

                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                        Log.w(TAG, "mDNS Stop discovery failed for $serviceType: $errorCode")
                    }

                    override fun onDiscoveryStarted(serviceType: String) {
                        Log.d(TAG, "mDNS Discovery started: $serviceType")
                    }

                    override fun onDiscoveryStopped(serviceType: String) {
                        Log.d(TAG, "mDNS Discovery stopped: $serviceType")
                    }

                    override fun onServiceFound(service: NsdServiceInfo) {
                        val type = service.serviceType
                        if (!isNasServiceType(type)) return

                        resolveMutex.withLock {
                            nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                    Log.w(TAG, "mDNS Resolve failed for ${serviceInfo.serviceName}: $errorCode")
                                    val host = serviceInfo.host
                                    if (host != null) {
                                        enqueueDevice(serviceInfo, host)
                                    }
                                }

                                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                    val host = serviceInfo.host ?: run {
                                        Log.w(TAG, "mDNS Resolved service has null host: ${serviceInfo.serviceName}")
                                        return
                                    }
                                    enqueueDevice(serviceInfo, host)
                                }
                            })
                        }
                    }

                    override fun onServiceLost(service: NsdServiceInfo) {
                        Log.d(TAG, "mDNS Service lost: ${service.serviceName}")
                    }
                }
                listeners.add(discoveryListener)
                nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start mDNS discovery for $serviceType", e)
            }
        }

        launch {
            delay(timeoutMs)
            close()
        }

        awaitClose {
            for (listener in listeners) {
                try {
                    nsdManager.stopServiceDiscovery(listener)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to stop mDNS discovery", e)
                }
            }
        }
    }

    private fun isNasServiceType(serviceType: String): Boolean {
        return NAS_SERVICE_TYPES.any { it.equals(serviceType, ignoreCase = true) }
    }

    private fun parseProtocols(serviceType: String): Set<NasProtocol> {
        val protocols = mutableSetOf<NasProtocol>()
        val normalizedType = serviceType.removeSuffix(".")
        when (normalizedType) {
            "_smb._tcp" -> protocols.add(NasProtocol.SMB)
            "_nfs._tcp" -> protocols.add(NasProtocol.NFS)
            "_ftp._tcp" -> protocols.add(NasProtocol.FTP)
            "_webdav._tcp" -> protocols.add(NasProtocol.WEBDAV)
            "_synology._tcp" -> {
                protocols.add(NasProtocol.SMB)
                protocols.add(NasProtocol.WEBDAV)
                protocols.add(NasProtocol.FTP)
            }
            "_qnap._tcp" -> {
                protocols.add(NasProtocol.SMB)
                protocols.add(NasProtocol.WEBDAV)
                protocols.add(NasProtocol.FTP)
            }
            "_truenas._tcp" -> {
                protocols.add(NasProtocol.SMB)
                protocols.add(NasProtocol.NFS)
            }
            "_fritzbox._tcp" -> protocols.add(NasProtocol.SMB)
            "_upnp._tcp", "_dlna._tcp" -> protocols.add(NasProtocol.UPNP)
            else -> { /* _afpovertcp._tcp und unbekannte Typen werden nicht als SMB gemappt */ }
        }
        return protocols
    }

    private fun parseAuthMethods(attributes: Map<String, ByteArray>): Set<String> {
        val methods = mutableSetOf<String>()
        val auth = attributes["auth"]?.toString(Charsets.UTF_8)
            ?: attributes["authmethods"]?.toString(Charsets.UTF_8)
            ?: attributes["username"]?.toString(Charsets.UTF_8)
        if (!auth.isNullOrBlank()) {
            auth.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { methods.add(it) }
        }
        return methods
    }

    private fun extractManufacturer(serviceName: String, attributes: Map<String, ByteArray>): String {
        val fromAttr = attributes["manufacturer"]?.toString(Charsets.UTF_8)
            ?: attributes["vendor"]?.toString(Charsets.UTF_8)
            ?: attributes["make"]?.toString(Charsets.UTF_8)
        if (!fromAttr.isNullOrBlank()) return fromAttr.trim()

        return when {
            serviceName.contains("Synology", ignoreCase = true) -> "Synology"
            serviceName.contains("QNAP", ignoreCase = true) -> "QNAP"
            serviceName.contains("TrueNAS", ignoreCase = true) -> "TrueNAS"
            serviceName.contains("FRITZ", ignoreCase = true) -> "AVM"
            serviceName.contains("ASUSTOR", ignoreCase = true) -> "ASUSTOR"
            serviceName.contains("UGREEN", ignoreCase = true) -> "UGREEN"
            serviceName.contains("Western Digital", ignoreCase = true)
                || serviceName.contains("WD ", ignoreCase = true) -> "Western Digital"
            else -> "Unbekannt"
        }
    }
}
