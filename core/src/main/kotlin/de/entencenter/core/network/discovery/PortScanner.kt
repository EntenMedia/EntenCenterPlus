package de.entencenter.core.network.discovery

import androidx.annotation.OptIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Ergebnis eines einzelnen Port-Scans.
 */
data class PortScanResult(
    val host: String,
    val port: Int,
    val isOpen: Boolean,
    val latencyMs: Long = -1,
    val protocolGuess: String? = null,
    val error: String? = null
)

/**
 * Führt TCP-Port-Scans auf einem Host durch, um NAS-Dienste zu entdecken.
 *
 * Der Scan verwendet kurze Timeouts und begrenzte Parallelität, um das lokale
 * Netzwerk und das Gerät nicht zu überlasten. UDP-basierte Dienste (z. B. SSDP)
 * werden hier nicht abgedeckt und gehören in [de.entencenter.core.network.discovery.SsdpScanner].
 */
class PortScanner(
    private val timeoutMs: Int = 2000,
    private val concurrency: Int = 100
) {

    companion object {
        /**
         * Häufig verwendete NAS-Ports (TCP).
         */
        val COMMON_NAS_PORTS: Set<Int> =
            setOf(
                21, // FTP
                22, // SSH / SFTP
                80, // HTTP / WebDAV
                139, // SMB / NetBIOS
                443, // HTTPS / WebDAV
                445, // SMB
                5000, // Synology DSM (HTTP)
                5001, // Synology DSM (HTTPS)
                8080, // QNAP QTS / alternative HTTP
                8081, // QNAP QTS / alternative HTTPS
                990, // FTPS (Kontrollverbindung)
                2049, // NFS
                5005, // alternative WebDAV
                5006, // alternative WebDAV
                2222, // alternative SSH / SFTP
                2121 // alternative FTP
            )

        /**
         * Liefert eine lesbare Protokoll-Vermutung für einen Port, falls bekannt.
         */
        fun protocolForPort(port: Int): String? = when (port) {
            21 -> "FTP"
            22 -> "SSH / SFTP"
            80 -> "HTTP / WebDAV"
            139 -> "SMB / NetBIOS"
            443 -> "HTTPS / WebDAV"
            445 -> "SMB"
            5000 -> "Synology DSM (HTTP)"
            5001 -> "Synology DSM (HTTPS)"
            8080 -> "QNAP QTS / HTTP"
            8081 -> "QNAP QTS / HTTPS"
            990 -> "FTPS"
            2049 -> "NFS"
            5005 -> "WebDAV"
            5006 -> "WebDAV"
            2222 -> "SSH / SFTP"
            2121 -> "FTP"
            else -> null
        }
    }

    /**
     * Scannt einen Host auf offene Ports.
     *
     * @param host Hostname oder IP-Adresse.
     * @param ports Zu scannende Ports.
     * @return Sortierte Liste der Scan-Ergebnisse (aufsteigend nach Port).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun scanHost(host: String, ports: Iterable<Int>): List<PortScanResult> {
        val portList = ports.toList().sorted()
        val inetAddress: InetAddress
        try {
            inetAddress = InetAddress.getByName(host)
        } catch (e: UnknownHostException) {
            Timber.e(e, "Host nicht auflösbar: $host")
            return portList.map { PortScanResult(host, it, false, error = "Host nicht auflösbar") }
        }

        return withContext(Dispatchers.IO.limitedParallelism(concurrency.coerceIn(1, 1000))) {
            coroutineScope {
                portList.map { port ->
                    async { scanPort(inetAddress, host, port) }
                }.awaitAll().sortedBy { it.port }
            }
        }
    }

    /**
     * Scannt die gängigsten NAS-Ports auf einem Host.
     */
    suspend fun scanCommonNasPorts(host: String): List<PortScanResult> =
        scanHost(host, COMMON_NAS_PORTS)

    /**
     * Scannt mehrere Hosts auf die gängigsten NAS-Ports.
     *
     * @param ips Liste von Hostnamen oder IP-Adressen.
     * @param timeout Verbindungs-Timeout in Millisekunden.
     * @return Sortierte Liste aller Scan-Ergebnisse (aufsteigend nach Host und Port).
     */
    suspend fun scan(ips: List<String>, timeout: Int = 2000): List<PortScanResult> {
        val scanner = PortScanner(timeoutMs = timeout, concurrency = this.concurrency)
        return withContext(Dispatchers.IO) {
            coroutineScope {
                ips.map { ip ->
                    async { scanner.scanCommonNasPorts(ip) }
                }.awaitAll().flatten().sortedBy(compareBy({ it.host }, { it.port }))
            }
        }
    }

    /**
     * Scannt einen einzelnen Port auf einem Host.
     *
     * Gibt sofort [PortScanResult.isOpen] = false zurück, falls der Host nicht aufgelöst werden kann.
     */
    internal suspend fun scanPort(inetAddress: InetAddress, host: String, port: Int): PortScanResult {
        val startTime = System.currentTimeMillis()
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(inetAddress, port), timeoutMs)
            val latency = System.currentTimeMillis() - startTime
            PortScanResult(
                host = host,
                port = port,
                isOpen = true,
                latencyMs = latency,
                protocolGuess = protocolForPort(port)
            )
        } catch (e: SocketTimeoutException) {
            Timber.d(e, "Port-Scan Timeout: $host:$port")
            PortScanResult(host, port, false, error = "Timeout")
        } catch (e: IOException) {
            Timber.d(e, "Port-Scan Fehler: $host:$port")
            PortScanResult(host, port, false, error = e.message ?: "IO-Fehler")
        } catch (e: Exception) {
            Timber.e(e, "Unerwarteter Port-Scan Fehler: $host:$port")
            PortScanResult(host, port, false, error = e.message ?: "Unbekannter Fehler")
        } finally {
            try {
                socket.close()
            } catch (e: IOException) {
                Timber.e(e, "Socket konnte nicht geschlossen werden: $host:$port")
            }
        }
    }
}
