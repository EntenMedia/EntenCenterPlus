package de.entencenter.core.data.livetv.provider

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.parser.M3uLiveParser
import de.entencenter.core.data.m3u.M3uEntryValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class M3uChannelProvider(
    private val playlist: CustomM3uPlaylist,
    private val parser: M3uLiveParser,
    private val validator: M3uEntryValidator = M3uEntryValidator()
) : ChannelProvider {

    override val providerId: String = "m3u_${playlist.id}"
    override val displayName: String = playlist.name
    override val type: String = "M3U"
    override val isCustom: Boolean = true

    private var channels: List<Channel> = emptyList()
    private var loaded = false

    override suspend fun loadChannels(): List<Channel> = withContext(Dispatchers.IO) {
        val content = if (playlist.filePath.isNotBlank()) {
            File(playlist.filePath).readText(StandardCharsets.UTF_8)
        } else {
            playlist.url.takeIf { it.isNotBlank() }
                ?.let { downloadText(it) }
                ?: error("M3U-Playlist ${playlist.id} hat weder URL noch Dateipfad")
        }

        val entries = parser.parse(content.byteInputStream())
        val result = entries
            .filter { validator.isValid(it) }
            .mapIndexed { index, entry ->
                Channel(
                    id = "${playlist.id}_$index",
                    providerId = this@M3uChannelProvider.providerId,
                    name = entry.name.takeIf { it.isNotBlank() }
                        ?: entry.streamUrl.substringAfterLast('/').takeIf { it.isNotBlank() }
                        ?: "Unbekannter Kanal",
                    position = null,
                    logoUrl = entry.logoUrl,
                    streamUrl = entry.streamUrl,
                    epgId = entry.tvgId,
                    groupTitle = entry.groupTitle,
                    isCustom = true,
                    lastUpdated = System.currentTimeMillis()
                )
            }
        channels = result
        loaded = true
        result
    }

    override suspend fun getChannel(channelId: String): Channel? {
        if (!loaded) {
            loadChannels()
        }
        return channels.firstOrNull { it.id == channelId }
    }

    override suspend fun getStreamInfo(channelId: String): StreamInfo? {
        val channel = getChannel(channelId) ?: return null
        return StreamInfo(
            channelId = channel.id,
            url = channel.streamUrl ?: "",
            contentType = "application/vnd.apple.mpegurl",
            headers = mapOf("User-Agent" to "EntenCenter/1.0"),
            isLive = true
        )
    }

    private suspend fun downloadText(urlString: String): String = withContext(Dispatchers.IO) {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        connection.apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            instanceFollowRedirects = true
            addRequestProperty("User-Agent", "EntenCenter/1.0")
            addRequestProperty("Accept", "*/*")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode} für $urlString")
            }
            connection.inputStream.use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
