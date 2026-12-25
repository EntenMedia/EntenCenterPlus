package de.entencenter.core.network.discovery

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Xml
import java.io.IOException
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.SocketException
import java.net.URL
import java.net.URLConnection
import java.nio.charset.StandardCharsets
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import de.entencenter.core.network.nas.NasResult

const val SSDP_MULTICAST_ADDRESS = "239.255.255.250"
const val SSDP_PORT = 1900
const val SSDP_MX = 3
const val SSDP_ST = "ssdp:all"

data class SsdpDevice(
    val usn: String,
    val st: String,
    val location: String,
    val server: String?,
    val ipAddress: String,
    val port: Int,
    val friendlyName: String?,
    val manufacturer: String?,
    val modelName: String?,
    val modelNumber: String?,
    val lastSeen: Long
)

class SsdpScanner @JvmOverloads constructor(
    private val context: Context
) {

    companion object {
        private const val M_SEARCH =
            "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: $SSDP_MULTICAST_ADDRESS:$SSDP_PORT\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: $SSDP_MX\r\n" +
            "ST: $SSDP_ST\r\n" +
            "\r\n"
    }

    private var multicastLock: WifiManager.MulticastLock? = null

    suspend fun scan(timeoutMs: Int = 5000): List<SsdpDevice> = scanInternal(timeoutMs)

    suspend fun scan(duration: Duration): NasResult<List<SsdpDevice>> {
        val timeoutMs = duration.inWholeMilliseconds.coerceAtLeast(100).toInt()
        return try {
            val devices = scanInternal(timeoutMs)
            NasResult.Success(devices)
        } catch (e: Exception) {
            NasResult.Failure(e)
        }
    }

    private suspend fun scanInternal(timeoutMs: Int): List<SsdpDevice> = withContext(Dispatchers.IO) {
        acquireMulticastLock()
        val socket = MulticastSocket(0).apply {
            setReuseAddress(true)
        }
        try {
            val multicastGroup = InetAddress.getByName(SSDP_MULTICAST_ADDRESS)
            socket.joinGroup(multicastGroup)
            socket.soTimeout = timeoutMs

            val devices = mutableListOf<SsdpDevice>()
            val seenUsns = mutableSetOf<String>()
            val endTime = System.currentTimeMillis() + timeoutMs

            val request = M_SEARCH.toByteArray(StandardCharsets.UTF_8)
            val packet = DatagramPacket(request, request.size, multicastGroup, SSDP_PORT)
            socket.send(packet)

            val buffer = ByteArray(8192)
            while (System.currentTimeMillis() < endTime) {
                val remaining = endTime - System.currentTimeMillis()
                if (remaining <= 0) break
                socket.soTimeout = remaining.toInt().coerceAtLeast(50)
                try {
                    val responsePacket = DatagramPacket(buffer, buffer.size)
                    socket.receive(responsePacket)
                    val response = String(responsePacket.data, 0, responsePacket.length, StandardCharsets.UTF_8)
                    val device = parseResponse(responsePacket, response)
                    if (device != null && seenUsns.add(device.usn)) {
                        devices.add(device)
                    }
                } catch (e: SocketException) {
                    break
                } catch (e: IOException) {
                    // Einzelne fehlerhafte Pakete werden ignoriert
                }
            }

            devices.toList()
        } finally {
            try {
                socket.close()
            } catch (e: IOException) {
                // Ignore
            }
            releaseMulticastLock()
        }
    }

    private fun acquireMulticastLock() {
        val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        multicastLock = wifiManager?.createMulticastLock("ssdp-scanner-lock")?.apply {
            setReferenceCounted(true)
            acquire()
        }
    }

    private fun releaseMulticastLock() {
        multicastLock?.release()
        multicastLock = null
    }

    private fun parseResponse(packet: DatagramPacket, response: String): SsdpDevice? {
        val lines = response.lines()
        var location = ""
        var usn = ""
        var st = ""
        var server: String? = null

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val colon = trimmed.indexOf(':')
            if (colon <= 0) continue
            val key = trimmed.substring(0, colon).trim().lowercase()
            val value = trimmed.substring(colon + 1).trim()
            when (key) {
                "location" -> location = value
                "usn" -> usn = value
                "st" -> st = value
                "server" -> server = value
            }
        }

        if (usn.isEmpty() || location.isEmpty()) return null

        val ipAddress = packet.address.hostAddress
        val port = packet.port
        val lastSeen = System.currentTimeMillis()

        var friendlyName: String? = null
        var manufacturer: String? = null
        var modelName: String? = null
        var modelNumber: String? = null

        try {
            val url = URL(location)
            val connection: URLConnection = url.openConnection()
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            connection.inputStream.use { stream ->
                val parser: XmlPullParser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                parser.input = stream
                var currentTag = ""
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    when (parser.eventType) {
                        XmlPullParser.START_TAG -> currentTag = parser.name.lowercase()
                        XmlPullParser.TEXT -> {
                            val text = parser.text.trim()
                            if (text.isNotEmpty()) {
                                when (currentTag) {
                                    "friendlyname" -> friendlyName = text
                                    "manufacturer" -> manufacturer = text
                                    "modelname" -> modelName = text
                                    "modelnumber" -> modelNumber = text
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // XML-Beschreibung optional, Fehler ignorieren
        }

        return SsdpDevice(
            usn = usn,
            st = st,
            location = location,
            server = server,
            ipAddress = ipAddress,
            port = port,
            friendlyName = friendlyName,
            manufacturer = manufacturer,
            modelName = modelName,
            modelNumber = modelNumber,
            lastSeen = lastSeen
        )
    }
}
