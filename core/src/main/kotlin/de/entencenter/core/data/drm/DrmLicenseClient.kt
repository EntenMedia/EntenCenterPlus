package de.entencenter.core.data.drm

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.text.RegexOption

class DrmLicenseException(message: String, cause: Throwable? = null) : Exception(message, cause)

class DrmLicenseClient(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 10_000
) {

    suspend fun refreshToken(drmConfig: DrmConfig): String {
        return withContext(Dispatchers.IO) {
            val url = URL(drmConfig.licenseServerUrl)
            val connection = url.openConnection()
            if (connection !is HttpURLConnection) {
                throw DrmLicenseException("Unsupported protocol for DRM license server: ${url.protocol}")
            }

            connection.apply {
                requestMethod = "POST"
                doOutput = true
                useCaches = false
                connectTimeout = connectTimeoutMs
                readTimeout = drmConfig.timeoutMs
                setRequestProperty("Content-Type", "application/xml; charset=utf-8")
                setRequestProperty("Accept", "application/xml")
                setRequestProperty("User-Agent", "EntenCenter/1.0")
                drmConfig.extraHeaders.forEach { (key, value) ->
                    setRequestProperty(key, value)
                }
                drmConfig.token?.let {
                    setRequestProperty("Authorization", "Bearer $it")
                }
            }

            val requestBody = buildRequestBody(drmConfig)
            connection.outputStream.use { outputStream: OutputStream ->
                outputStream.write(requestBody)
                outputStream.flush()
            }

            val responseCode = connection.responseCode
            val responseBody = readStream(connection.inputStream)

            if (responseCode !in 200..299) {
                val errorBody = try {
                    readStream(connection.errorStream)
                } catch (e: Exception) {
                    ""
                }
                throw DrmLicenseException(
                    "DRM license request failed with HTTP $responseCode. Response: $errorBody",
                    IOException("HTTP $responseCode")
                )
            }

            val token = extractToken(responseBody, drmConfig.drmType)
            if (token.isBlank()) {
                throw DrmLicenseException(
                    "DRM server response did not contain a token or license. Response: $responseBody"
                )
            }
            token
        }
    }

    private fun buildRequestBody(config: DrmConfig): ByteArray {
        val challengeString = config.challenge?.let { String(it, StandardCharsets.UTF_8) } ?: ""
        return """<?xml version="1.0" encoding="utf-8"?>
<drmLicenseRequest>
    <drmType>${config.drmType}</drmType>
    <contentId>${config.contentId ?: ""}</contentId>
    <challenge>${challengeString}</challenge>
    <token>${config.token ?: ""}</token>
</drmLicenseRequest>""".trimIndent().toByteArray(StandardCharsets.UTF_8)
    }

    private fun readStream(inputStream: InputStream?): String {
        inputStream?.use { stream ->
            val reader = BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8))
            return reader.readText()
        }
        return ""
    }

    private fun extractToken(body: String, drmType: String): String {
        val tagNames = listOf("token", "license", "licenseToken", "drmToken")
        for (tag in tagNames) {
            val regex = Regex("""<$tag[^>]*>(.*?)</$tag>""", RegexOption.DOTALL)
            val match = regex.find(body)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1].trim()
            }
        }
        return if (body.length <= 1024 && !body.contains("<")) body.trim() else ""
    }
}
