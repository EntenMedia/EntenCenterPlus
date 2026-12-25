package de.entencenter.core.network.wol

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketException
import java.net.UnknownHostException
import java.util.regex.Pattern

/**
 * Sendet Wake-on-LAN Magic Packets, um NAS-Geräte aus dem Schlafmodus zu wecken.
 *
 * Das Magic Packet besteht aus 6 Bytes 0xFF (Synchronisationsstream) gefolgt von 16 Wiederholungen
 * der Ziel-MAC-Adresse (insgesamt 102 Bytes) und wird als UDP-Datagramm an den Broadcast-Port 9
 * (alternativ 7) gesendet.
 */
class WakeOnLan {

    companion object {

        private const val DEFAULT_PORT = 9
        private const val DEFAULT_BROADCAST_ADDRESS = "255.255.255.255"
        private const val SYNC_STREAM_LENGTH = 6
        private const val MAC_REPETITIONS = 16
        private const val MAC_ADDRESS_LENGTH = 6
        private const val MAGIC_PACKET_LENGTH = SYNC_STREAM_LENGTH + MAC_REPETITIONS * MAC_ADDRESS_LENGTH // 102

        private val MAC_PATTERN =
            Pattern.compile("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$|^([0-9A-Fa-f]{2}-){5}[0-9A-Fa-f]{2}$|^[0-9A-Fa-f]{12}$|^([0-9A-Fa-f]{4}\\.){2}[0-9A-Fa-f]{4}$")
    }

    /**
     * Sendet ein Wake-on-LAN Magic Packet an die angegebene MAC-Adresse.
     *
     * @param macAddress MAC-Adresse des Zielgeräts (z. B. "AA:BB:CC:DD:EE:FF",
     *                   "AA-BB-CC-DD-EE-FF", "AABBCCDDEEFF" oder "AABB.CCDD.EEFF")
     * @param broadcastAddress Broadcast-IP-Adresse des Zielnetzwerks (Standard: 255.255.255.255)
     * @param port UDP-Zielport (Standard: 9, alternativ 7)
     * @throws IllegalArgumentException wenn die MAC-Adresse oder der Port ungültig ist
     * @throws IOException wenn das Paket nicht gesendet werden kann
     */
    suspend fun sendMagicPacket(
        macAddress: String,
        broadcastAddress: String = DEFAULT_BROADCAST_ADDRESS,
        port: Int = DEFAULT_PORT
    ) {
        require(MAC_PATTERN.matcher(macAddress).matches()) {
            "Ungültige MAC-Adresse: $macAddress"
        }
        require(port in 1..65535) {
            "Ungültiger UDP-Port: $port"
        }

        val macBytes = parseMacAddress(macAddress)
        val packet = buildMagicPacket(macBytes)

        withContext(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                socket.isBroadcast = true
                val address = InetAddress.getByName(broadcastAddress)
                val datagram = DatagramPacket(packet, packet.size, address, port)
                socket.send(datagram)
            } catch (e: UnknownHostException) {
                throw IOException("Unbekannte Broadcast-Adresse: $broadcastAddress", e)
            } catch (e: SocketException) {
                throw IOException(
                    "UDP-Socket konnte nicht geöffnet werden (Broadcast möglicherweise nicht erlaubt)",
                    e
                )
            } catch (e: IOException) {
                throw IOException("Fehler beim Senden des Wake-on-LAN-Pakets", e)
            } finally {
                socket?.close()
            }
        }
    }

    private fun parseMacAddress(macAddress: String): ByteArray {
        val cleaned =
            macAddress
                .replace(":", "")
                .replace("-", "")
                .replace(".", "")
                .uppercase()
        require(cleaned.length == 12) {
            "MAC-Adresse muss nach Entfernen von Trennzeichen 12 Hex-Zeichen enthalten"
        }
        return ByteArray(MAC_ADDRESS_LENGTH).also { bytes ->
            for (i in 0 until MAC_ADDRESS_LENGTH) {
                val hex = cleaned.substring(i * 2, i * 2 + 2)
                bytes[i] = java.lang.Integer.parseInt(hex, 16).toByte()
            }
        }
    }

    private fun buildMagicPacket(macAddress: ByteArray): ByteArray {
        require(macAddress.size == MAC_ADDRESS_LENGTH) {
            "MAC-Adresse muss genau 6 Bytes lang sein"
        }
        return ByteArray(MAGIC_PACKET_LENGTH).also { packet ->
            // Synchronisationsstream: 6 Bytes 0xFF
            for (i in 0 until SYNC_STREAM_LENGTH) {
                packet[i] = 0xFF.toByte()
            }
            // 16 Wiederholungen der MAC-Adresse
            repeat(MAC_REPETITIONS) {
                System.arraycopy(
                    macAddress,
                    0,
                    packet,
                    SYNC_STREAM_LENGTH + it * MAC_ADDRESS_LENGTH,
                    MAC_ADDRESS_LENGTH
                )
            }
        }
    }
}
