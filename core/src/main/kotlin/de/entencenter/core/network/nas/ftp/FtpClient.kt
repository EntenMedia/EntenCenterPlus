package de.entencenter.core.network.nas.ftp

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Ein einfacher, blockierender FTP/FTPS-Client für den Zugriff auf NAS-Systeme.
 * Unterstützt den passiven Datenkanal (PASV/EPSV), explizites und implizites FTPS
 * sowie Binär- und ASCII-Übertragungsmodus.
 */
class FtpException(
    message: String,
    cause: Throwable? = null,
    val replyCode: Int = -1
) : Exception(message, cause)

data class FtpFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long
)

class FtpClient private constructor(
    private val controlSocket: Socket,
    private val reader: BufferedReader,
    private val writer: BufferedWriter,
    private val sslSocketFactory: SSLSocketFactory?,
    private val isSsl: Boolean,
    private val connectTimeoutMs: Int,
    private val socketTimeoutMs: Int
) {

    private var connected = true
    private var currentDirectory = "/"

    val isConnected: Boolean
        get() = connected && controlSocket.isConnected && !controlSocket.isClosed

    companion object {

        /**
         * Stellt eine FTP- oder FTPS-Verbindung her.
         *
         * @param host Hostname oder IP-Adresse des NAS
         * @param port Steuerungsport (21 für FTP, 990 für implizites FTPS)
         * @param useSsl ob SSL/TLS verwendet werden soll
         * @param implicitSsl ob implizites SSL (Port 990) verwendet wird; andernfalls explizites AUTH TLS
         * @param connectTimeoutMs Verbindungs-Timeout in Millisekunden
         * @param socketTimeoutMs Socket-Timeout in Millisekunden
         */
        fun connect(
            host: String,
            port: Int = 21,
            useSsl: Boolean = false,
            implicitSsl: Boolean = false,
            connectTimeoutMs: Int = 15_000,
            socketTimeoutMs: Int = 30_000
        ): FtpClient {
            val socket = Socket()
            socket.connect(InetSocketAddress(host, port), connectTimeoutMs)
            socket.soTimeout = socketTimeoutMs
            socket.tcpNoDelay = true

            var sslSocketFactory: SSLSocketFactory? = null
            var isSsl = false

            var currentSocket = socket
            var reader: BufferedReader
            var writer: BufferedWriter

            if (useSsl && implicitSsl) {
                sslSocketFactory = SSLSocketFactory.getDefault()
                val sslSocket = sslSocketFactory.createSocket(socket, host, port, true) as SSLSocket
                sslSocket.soTimeout = socketTimeoutMs
                sslSocket.startHandshake()
                currentSocket = sslSocket
                isSsl = true
            }

            reader = BufferedReader(InputStreamReader(currentSocket.inputStream, StandardCharsets.UTF_8))
            writer = BufferedWriter(OutputStreamWriter(currentSocket.outputStream, StandardCharsets.UTF_8))

            // Willkommensbanner lesen (erwartet 220)
            val welcome = readResponse(reader)
            if (!welcome.startsWith("220")) {
                closeQuietly(socket)
                throw FtpException("Unerwartete FTP-Antwort beim Verbinden: $welcome", replyCode = parseReplyCode(welcome))
            }

            if (useSsl && !implicitSsl) {
                // Explizites FTPS: AUTH TLS auf dem Klartext-Kanal
                sendCommand(writer, "AUTH TLS")
                val authResponse = readResponse(reader)
                if (!authResponse.startsWith("234")) {
                    closeQuietly(socket)
                    throw FtpException("Server unterstützt kein explizites FTPS (AUTH TLS): $authResponse", replyCode = parseReplyCode(authResponse))
                }

                sslSocketFactory = SSLSocketFactory.getDefault()
                val sslSocket = sslSocketFactory.createSocket(socket, host, port, true) as SSLSocket
                sslSocket.soTimeout = socketTimeoutMs
                sslSocket.startHandshake()
                currentSocket = sslSocket
                isSsl = true

                reader = BufferedReader(InputStreamReader(currentSocket.inputStream, StandardCharsets.UTF_8))
                writer = BufferedWriter(OutputStreamWriter(currentSocket.outputStream, StandardCharsets.UTF_8))

                // Schutzbuffer und privater Datenkanal
                sendCommandExpecting(writer, reader, "PBSZ 0", 200)
                sendCommandExpecting(writer, reader, "PROT P", 200)
            }

            // Binärmodus als Standard
