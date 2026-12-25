package de.entencenter.core.data.livetv.parser

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.StreamReference
import de.entencenter.core.data.livetv.model.StreamType
import java.util.UUID

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String, providerId: String = "custom_m3u"): List<Channel> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<Channel>()
        val seenUrls = mutableSetOf<String>()

        var pendingName: String? = null
        var pendingGroup: String? = null
        var pendingLogo: String? = null
        var pendingEpgId: String? = null

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> continue
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val commaIndex = line.indexOf(',')
                    pendingName = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else "Sender"
                    val attrs = attrRegex.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    pendingGroup = attrs["group-title"]?.takeIf { it.isNotBlank() } ?: "Eigene M3U"
                    pendingLogo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                    pendingEpgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                }
                line.startsWith("#") -> continue
                else -> {
                    if (seenUrls.add(line)) {
                        val streamType = when {
                            line.contains(".m3u8", ignoreCase = true) -> StreamType.HLS
                            line.contains(".mpd", ignoreCase = true) -> StreamType.DASH
                            line.startsWith("rtsp://", ignoreCase = true) -> StreamType.RTSP
                            line.startsWith("rtmp://", ignoreCase = true) -> StreamType.RTMP
                            else -> StreamType.HTTP
                        }
                        result.add(
                            Channel(
                                id = "m3u_${UUID.randomUUID().toString().take(8)}",
                                providerId = providerId,
                                name = pendingName?.takeIf { it.isNotBlank() } ?: line.substringAfterLast('/'),
                                logoUrl = pendingLogo,
                                group = pendingGroup ?: "Eigene M3U",
                                position = result.size,
                                epgId = pendingEpgId,
                                streamReference = StreamReference(uri = line, type = streamType)
                            )
                        )
                    }
                    pendingName = null
                    pendingGroup = null
                    pendingLogo = null
                    pendingEpgId = null
                }
            }
        }
        return result
    }
}
