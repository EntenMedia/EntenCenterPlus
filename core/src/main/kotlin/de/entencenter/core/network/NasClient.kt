package de.entencenter.core.network

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.IvParameterSpec
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Protokolle, die der NasClient verwalten kann.
 */
enum class NasProtocol(val label: String) {
    SMB("SMB 2/3"),
    WEBDAV("WebDAV (HTTPS)"),
    FTP("FTP"),
    FTPS("FTP über TLS"),
    SFTP("SFTP"),
    UPNP("UPnP / DLNA"),
    NFS("NFS"),
    MANUFACTURER("Hersteller-Schnittstelle")
}

/**
 * Konfiguration eines NAS-Geräts.
 */
data class NasDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: NasProtocol,
    val username: String? = null,
    val credentialId: String? = null,
    val useSsl: Boolean = false,
    val localAddress: String? = null,
    val remoteAddress: String? = null,
    val wolMacAddress: String? = null,
    val wolBroadcastAddress: String = "255.255.255.255",
    val wolPort: Int = 9,
    val fskRating: Int = 0,
    val tokenless: Boolean = false,
    val authToken: String? = null,
    val lastConnected: Long = 0,
    val isAvailable: Boolean = false
) {
    fun effectiveAddress(): String = localAddress ?: host
    fun effectivePort(): Int = if (port <= 0) defaultPortForProtocol() else port

    private fun defaultPortForProtocol(): Int = when (protocol) {
        NasProtocol.SMB -> 445
        NasProtocol.WEBDAV, NasProtocol.FTPS -> if (useSsl) 443 else 80
        NasProtocol.FTP -> 21
        NasProtocol.SFTP -> 22
        NasProtocol.UPNP -> 1900
        NasProtocol.NFS -> 2049
        NasProtocol.MANUFACTURER -> 80
    }
}

/**
 * Datei oder Ordner auf dem NAS.
 */
data class NasFile(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val mimeType: String? = null,
    val isReadable: Boolean = true,
    val isWritable: Boolean = false
)

/**
 * Freigabe (Share) auf dem NAS.
 */
data class NasShare(
    val name: String,
    val path: String,
    val protocol: NasProtocol,
    val isAvailable: Boolean
)

/**
 * Ergebnis eines Verbindungsversuchs.
 */
data class ConnectionResult(
    val success: Boolean,
    val message: String,
    val connection: NasConnection? = null
)

/**
 * Fehler des NAS-Clients.
 */
sealed class NasError {
    object NotConnected : NasError()
    data class AuthFailed(val reason: String) : NasError()
    data class NetworkUnreachable(val cause: Throwable) : NasError()
    data class ProtocolUnsupported(val protocol: NasProtocol) : NasError()
    data class IoError(val cause: Throwable) : NasError()
    data class NotFound(val path: String) : NasError()
}

/**
 * Aktive Verbindung zu einem NAS.
 */
interface NasConnection : Closeable {
    val device: NasDevice
    val isConnected: Boolean

    fun connect(): Unit
    fun listShares(): List<NasShare>
    fun listFiles(path: String): List<NasFile>
    fun fileExists(path: String): Boolean
    fun downloadFile(remotePath: String, localDestination: File): Boolean
    fun uploadFile(localSource: File, remotePath: String): Boolean
    fun deleteFile(path: String): Boolean
    fun createFolder(path: String): Boolean
    fun getFreeSpace(path: String): Long
}

/**
 * Speichert Anmeldedaten verschlüsselt im Android Keystore (AES-256).
 */
class EncryptedCredentialStore(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "entencenter_nas_credentials",
        Context.MODE_PRIVATE
    )
    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    }
    private val alias = "entencenter_nas_credential_v1"

    init {
        ensureKey()
    }

    private fun ensureKey() {
        if (!keyStore.containsAlias(alias)) {
            val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                .setRandomizedEncryptionRequired(false)
                .build()
            generator.init(spec)
            generator.generateKey()
        }
    }

    private fun secretKey(): javax.crypto.SecretKey =
        keyStore.getKey(alias, null) as javax.crypto.SecretKey

    fun storeCredential(id: String, username: String, password: String) {
        val encrypted = encrypt(password)
        prefs.edit()
            .putString("${id}_user", username)
            .putString("${id}_pw", encrypted)
            .apply()
    }

    fun loadCredential(id: String): Pair<String, String>? {
        val user = prefs.getString("${id}_user") ?: return null
        val encrypted = prefs.getString("${id}_pw") ?: return null
        return Pair(user, decrypt(encrypted))
    }

    fun deleteCredential(id: String) {
        prefs.edit().remove("${id}_user").remove("${id}_pw").apply()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS7Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + cipherText.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun decrypt(cipherTextBase64: String): String {
        val combined = Base64.getDecoder().decode(cipherTextBase64)
        val iv = Arrays.copyOfRange(combined, 0, 16)
        val cipherText = Arrays.copyOfRange(combined, 16, combined.size)
        val cipher = Cipher.getInstance("AES/CBC/PKCS7Padding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), IvParameterSpec(iv))
        val plain = cipher.doFinal(cipherText)
        return String(plain, StandardCharsets.UTF_8)
    }
}

/**
 * WebDAV-Verbindung über HttpURLConnection / HttpsURLConnection.
 */
class WebDavNasConnection(
    private val device: NasDevice,
    private val store: EncryptedCredentialStore
) : NasConnection {
    private var connected = false
    private var baseUrl: String = ""

    override val isConnected: Boolean get() = connected

    override fun connect() {
        val scheme = if (device.useSsl) "https" else "http"
        baseUrl = "$scheme://${device.host}:${device.effectivePort()}"
        val creds = device.credentialId?.let { store.loadCredential(it) }
        if (creds != null) {
            val auth = Base64.getEncoder().encodeToString("${creds.first}:${creds.second}".toByteArray())
            // Auth wird pro Request im Header gesetzt.
        }
        connected = true
    }

    private fun request(method: String, path: String, body: Array<Byte>? = null, extraHeaders: Map<String, String> = emptyMap()): HttpURLConnection {
        val url = URL("$baseUrl${encodePath(path)}")
        val connection = if (device.useSsl) url.openConnection() as HttpsURLConnection else url.openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 10000
        connection.readTimeout = 30000
        connection.doOutput = body != null
        connection.setRequestProperty("Accept", "*/*")
        connection.setRequestProperty("Accept-Language", "de-DE,de;q=0.9")
        device
