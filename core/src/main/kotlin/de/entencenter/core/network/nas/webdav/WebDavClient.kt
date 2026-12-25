package de.entencenter.core.network.nas.webdav

import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasFile
import de.entencenter.core.network.nas.NasResult
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.KeyManagementException
import java.security.KeyStoreException
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Locale
import java.util.zip.GZIPInputStream
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.NodeList
import org.xml.sax.InputSource

class WebDavClient private constructor(
    private val config: NasConfig,
    private val sslContext: SSLContext,
    private val hostnameVerifier: HostnameVerifier,
    private val connectTimeoutMs: Int,
    private val readTimeoutMs: Int
) {

    companion object {
        private const val DEFAULT_CONNECT_TIMEOUT_MS = 15_000
        private const val DEFAULT_READ_TIMEOUT_MS = 30_000

        fun create(config: NasConfig): WebDavClient {
            return WebDavClient(
                config = config,
                sslContext = buildSslContext(config),
                hostnameVerifier = buildHostnameVerifier(config),
                connectTimeoutMs = DEFAULT_CONNECT_TIMEOUT_MS,
                readTimeoutMs = DEFAULT_READ_TIMEOUT_MS
            )
        }

        private fun buildSslContext(config: NasConfig): SSLContext {
            return try {
                val algorithm = TrustManagerFactory.getDefaultAlgorithm()
                val factory = TrustManagerFactory.getInstance(algorithm)
                factory.init(null)
                val trustManagers = factory.trustManagers
                val defaultX509 = trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
                val x509TrustManager = if (config.allowSelfSignedCertificates == true || defaultX509 == null) {
                    object : X509TrustManager {
                        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                    }
                } else {
                    defaultX509
                }
                val context = SSLContext.getInstance("TLS")
                context.init(null, arrayOf(x509TrustManager), SecureRandom())
                context
            } catch (e: NoSuchAlgorithmException | KeyManagementException | KeyStoreException) {
                SSLContext.getDefault()
            }
        }

        private fun buildHostnameVerifier(config: NasConfig): HostnameVerifier {
            return if (config.allowSelfSignedCertificates == true) {
                HostnameVerifier { _, _ -> true }
            } else {
                HttpsURLConnection.getDefaultHostnameVerifier()
            }
        }
    }

    private fun openConnection(requestUrl: URL): HttpURLConnection {
        val connection = requestUrl.openConnection() as HttpURLConnection
        if (connection is HttpsURLConnection) {
            connection.sslSocketFactory = sslContext.socketFactory
            connection.hostnameVerifier = hostnameVerifier
        }
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.useCaches = false
        config.username?.takeIf { it.isNotEmpty() }?.let { user ->
            val password = config.password ?: ""
            val credentials = "$user:$password".toByteArray(StandardCharsets.UTF_8)
            val encoded = Base64.getEncoder().encodeToString(credentials)
            connection.setRequestProperty("Authorization", "Basic $encoded")
        }
        return connection
    }

    fun propfind(url: String, depth: String = "1"): NasResult<String> {
        return try {
            val requestUrl = URL(url)
            val connection = openConnection(requestUrl) as HttpURLConnection
            connection.requestMethod = "PROPFIND"
            connection.doInput = true
            connection.doOutput = false
            connection.setRequestProperty("Depth", depth)
            connection.setRequestProperty("Content-Type", "application/xml; charset=utf-8")
            connection.connect()

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val inputStream = connection.inputStream
                val stream = if (connection.contentEncoding?.equals("gzip", ignoreCase = true) == true) {
                    GZIPInputStream(inputStream)
                } else {
                    inputStream
                }
                val body = stream.readBytes()
                stream.close()
                connection.disconnect()
                NasResult.Success(String(body, StandardCharsets.UTF_8))
            } else {
                val errorStream = connection.errorStream
                val errorBody = if (errorStream != null) errorStream.readBytes() else ByteArray(0)
                connection.disconnect()
                NasResult.Error(
                    NasException(
                        "PROPFIND failed with HTTP $responseCode: ${String(errorBody, StandardCharsets.UTF_8)}"
                    )
                )
            }
        } catch (e: IOException) {
            NasResult.Error(NasException("PROPFIND request failed", e))
        }
    }

    fun listFolder(url: String): NasResult<List<NasFile>> {
        return when (val result = propfind(url, "1")) {
            is NasResult.Success -> {
                try {
                    NasResult.Success(parsePropfindXml(result.data, url))
                } catch (e: Exception) {
                    NasResult.Error(NasException("Failed to parse WebDAV folder listing", e))
                }
            }
            is NasResult.Error -> NasResult.Error(result.exception)
        }
    }

    private fun parsePropfindXml(xml: String, baseUrl: String): List<NasFile> {
        val files = mutableListOf<NasFile>()
        try {
            val factory = DocumentBuilderFactory.newInstance()
            factory.setNamespaceAware(true)
            val builder = factory.newDocumentBuilder()
            val source = InputSource(StringReader(xml))
            val document: Document = builder.parse(source)
            val responseElements: NodeList = document.getElementsByTagNameNS("DAV:", "response")
            for (i in 0 until responseElements.length) {
                val response = responseElements.item(i) as org.w3c.dom.Element
                val hrefElement = response.getElementsByTagNameNS("DAV:", "href").item(0) as? org.w3c.dom.Element
                val href = hrefElement?.textContent?.trim() ?: continue
                val decodedPath = URLDecoder.decode(href, StandardCharsets.UTF_8.name())
                val isCollection = response.getElementsByTagNameNS("DAV:", "collection").length > 0

                var size: Long = -1
                var lastModified: Long = -1
                var contentType: String? = null

                val propstatElements: NodeList = response.getElementsByTagNameNS("DAV:", "propstat")
                for (j in 0 until propstatElements.length) {
                    val propstat = propstatElements.item(j) as org.w3c.dom.Element
                    val statusElement = propstat.getElementsByTagNameNS("DAV:", "status").item(0) as? org.w3c.dom.Element
                    val status = statusElement?.textContent ?: ""
                    if (!status.contains("200")) continue

                    val propElement = propstat.getElementsByTagNameNS("DAV:", "prop").item(0) as? org.w3c.dom.Element
                        ?: continue
                    val getContentLength = propElement.getElementsByTagNameNS("DAV:", "getcontentlength").item(0) as? org.w3c.dom.Element
                    size = getContentLength?.textContent?.toLongOrNull() ?: -1
                    val getLastModified = propElement.getElementsByTagNameNS("DAV:", "getlastmodified").item(0) as? org.w3c.dom.Element
                    lastModified = parseHttpDate(getLastModified?.textContent) ?: -1
                    val getContentType = propElement.getElementsByTagNameNS("DAV:", "getcontenttype").item(0) as? org.w3c.dom.Element
                    contentType = getContentType?.textContent?.takeIf { it.isNotEmpty() }
                    break
                }

                val name = decodedPath.substringAfterLast('/').takeIf { it.isNotEmpty() } ?: decodedPath
                val file = NasFile(
                    name = name,
                    path = decodedPath,
                    size = size,
                    lastModified = lastModified,
                    isFolder = isCollection,
                    mimeType = contentType,
                    url = decodedPath
                )
                files.add(file)
            }
        } catch (e: Exception) {
            // Best-effort parsing; return whatever was collected
        }
        return files
    }

    private fun parseHttpDate(dateString: String?): Long? {
        if (dateString.isNullOrBlank()) return null
        return try {
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
                .parse(dateString)?.time
        } catch (e: Exception) {
            null
        }
    }

    fun get(url: String, range: String? = null): NasResult<InputStream> {
        return try {
            val requestUrl = URL(url)
            val connection = openConnection(requestUrl) as HttpURLConnection
            connection.requestMethod = "GET"
            connection.doInput = true
            connection.doOutput = false
            range?.let { connection.setRequestProperty("Range", it) }
            connection.connect()

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_PARTIAL) {
                val input = connection.inputStream
                NasResult.Success(CloseableInputStream(input, connection))
            } else {
                val errorStream = connection.errorStream
                if (errorStream != null) {
                    errorStream.readBytes()
                }
                connection.disconnect()
                NasResult.Error(NasException("GET failed with HTTP $responseCode"))
            }
        } catch (e: IOException) {
            NasResult.Error(NasException("GET request failed", e))
        }
    }

    private class CloseableInputStream(
        private val input: InputStream,
        private val connection: HttpURLConnection
    ) : FilterInputStream(input) {
        override fun close() {
            try {
                super.close()
            } finally {
                connection.disconnect()
            }
        }
    }

    fun download(url: String, destination: File, range: String? = null): NasResult<Unit> {
        return when (val result = get(url, range)) {
            is NasResult.Success -> {
                try {
                    destination.parentFile.mkdirs()
                    result.data.use { src ->
                        FileOutputStream(destination).use { dst ->
                            src.copyTo(dst, 8192)
                        }
                    }
                    NasResult.Success(Unit)
                } catch (e: IOException) {
                    NasResult.Error(NasException("Download failed", e))
                }
            }
            is NasResult.Error -> NasResult.Error(result.exception)
        }
    }

    fun put(url: String, data: ByteArray): NasResult<Unit> {
        return try {
            val requestUrl = URL(url)
            val connection = openConnection(requestUrl) as HttpURLConnection
            connection.requestMethod = "PUT"
            connection.doInput = true
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/octet-stream")
            connection.setRequestProperty("Content-Length", data.size.toString())
            connection.connect()

            connection.outputStream.use { output ->
                output.write(data)
                output.flush()
            }

            val responseCode = connection.responseCode
            connection.disconnect()
            if (responseCode in 200..299) {
                NasResult.Success(Unit)
            } else {
                NasResult.Error
