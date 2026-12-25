package de.entencenter.core.data.m3u

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import kotlin.io.lineSequence

data class M3uHeader(
    val epgUrl: String? = null,
    val isValid: Boolean = true
)

data class M3uEntry(
    val id: String,
    val tvgId: String?,
    val tvgName: String?,
    val tvgLogo: String?,
    val groupTitle: String?,
    val title: String,
    val url: String,
    val rawLine: String = "",
    val options: Map<String, String> = emptyMap(),
    val epgUrl: String? = null,
    val isValid: Boolean = true,
    val error: String? = null
)

private data class ExtinfInfo(
    val duration: Int?,
    val tvgId: String?,
    val tvgName: String?,
    val tvgLogo: String?,
    val groupTitle: String?,
    val title: String
)

class M3uParser private constructor() {

    companion object {

        fun parse(inputStream: InputStream): Sequence<M3uEntry> = sequence {
            inputStream.use { stream ->
                val reader = BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8))
                val seenUrls = mutableSetOf<String>()
                val seenTvgIds = mutableSetOf<String>()
                var playlistEpgUrl: String? = null
                var pendingOptions = mutableMapOf<String, String>()
                var pendingExtinf: ExtinfInfo? = null

                for (rawLine in reader.lineSequence()) {
                    val line = rawLine.trim()

                    if (line.isEmpty()) {
                        continue
                    }

                    if (!line.startsWith("#")) {
                        val url = line
                        if (url.isNotBlank()) {
                            val extinf = pendingExtinf
                            val options = pendingOptions.toMap()
                            pendingExtinf = null
                            pendingOptions.clear()

                            val entry = buildEntry(
                                url = url,
                                rawLine = rawLine,
                                extinf = extinf,
                                options = options,
                                playlistEpgUrl = playlistEpgUrl,
                                seenUrls = seenUrls,
                                seenTvgIds = seenTvgIds
                            )

                            if (entry.isValid) {
                                seenUrls.add(entry.url)
                                entry.tvgId?.let { seenTvgIds.add(it) }
                                yield(entry)
                            }
                        } else {
                            pendingExtinf = null
                            pendingOptions.clear()
                        }
                        continue
                    }

                    when {
                        line.startsWith("#EXTM3U", ignoreCase = true) -> {
                            playlistEpgUrl = extractEpgUrl(line)
                            pendingOptions.clear()
                            pendingExtinf = null
                        }

                        line.startsWith("#EXTINF", ignoreCase = true) -> {
                            pendingExtinf = parseExtinf(line)
                        }

                        line.startsWith("#EXTVLCOPT", ignoreCase = true) -> {
                            val (key, value) = parseDirectiveOption(line)
                            if (key.isNotBlank()) {
                                pendingOptions[key] = value
                            }
                        }

                        line.startsWith("#KODIPROP", ignoreCase = true) -> {
                            val (key, value) = parseDirectiveOption(line)
                            if (key.isNotBlank()) {
                                pendingOptions["kodiprop.$key"] = value
                            }
                        }

                        else -> {
                            // Unbekannte Direktive (z. B. #EXT-X-*) wird ignoriert
                        }
                    }
                }
            }
        }
    }

    private fun buildEntry(
        url: String,
        rawLine: String,
        extinf: ExtinfInfo?,
        options: Map<String, String>,
        playlistEpgUrl: String?,
        seenUrls: MutableSet<String>,
        seenTvgIds: MutableSet<String>
    ): M3uEntry {
        val tvgId = extinf?.tvgId
        val tvgName = extinf?.tvgName
        val tvgLogo = extinf?.tvgLogo
        val groupTitle = extinf?.groupTitle
        val title = extinf?.title?.ifBlank { url } ?: url

        if (url in seenUrls) {
            return M3uEntry(
                id = url,
                tvgId = tvgId,
                tvgName = tvgName,
                tvgLogo = tvgLogo,
                groupTitle = groupTitle,
                title = title,
                url = url,
                rawLine = rawLine,
                options = options,
                epgUrl = playlistEpgUrl,
                isValid = false,
                error = "Duplicate URL"
            )
        }

        if (tvgId != null && tvgId in seenTvgIds) {
            return M3uEntry(
                id = tvgId,
                tvgId = tvgId,
                tvgName = tvgName,
                tvgLogo = tvgLogo,
                groupTitle = groupTitle,
                title = title,
                url = url,
                rawLine = rawLine,
                options = options,
                epgUrl = playlistEpgUrl,
                isValid = false,
                error = "Duplicate tvg-id"
            )
        }

        val id = tvgId?.takeIf { it.isNotBlank() } ?: url

        return M3uEntry(
            id = id,
            tvgId = tvgId,
            tvgName = tvgName,
            tvgLogo = tvgLogo,
            groupTitle = groupTitle,
            title = title,
            url = url,
            rawLine = rawLine,
            options = options,
            epgUrl = playlistEpgUrl,
            isValid = true
        )
    }

    private fun parseExtinf(line: String): ExtinfInfo {
        val afterExtinf = line.substringAfter("#EXTINF", ignoreCase = true).trimStart()
        val commaIndex = afterExtinf.indexOf(',')

        val attributesPart: String
        val title: String

        if (commaIndex == -1) {
            attributesPart = afterExtinf
            title = ""
        } else {
            attributesPart = afterExtinf.substring(0, commaIndex).trim()
            title = afterExtinf.substring(commaIndex + 1).trim()
        }

        var duration: Int? = null
        val tokens = attributesPart.split(" ", limit = 2)
        if (tokens.isNotEmpty()) {
            duration = tokens[0].trim().toIntOrNull()
        }

        val attrPart = if (tokens.size > 1) tokens[1] else ""

        return ExtinfInfo(
            duration = duration,
            tvgId = extractAttribute(attrPart, "tvg-id"),
            tvgName = extractAttribute(attrPart, "tvg-name"),
            tvgLogo = extractAttribute(attrPart, "tvg-logo"),
            groupTitle = extractAttribute(attrPart, "group-title"),
            title = title
        )
    }

    private fun extractAttribute(attributeString: String, name: String): String? {
        val regex = Regex("""(?i)$name\s*=\s*"([^"]*)"""")
        return regex.find(attributeString)?.groupValues?.get(1)
    }

    private fun extractEpgUrl(line: String): String? {
        val regex = Regex("""(?i)(?:url-tvg|x-tvg-url)\s*=\s*"([^"]*)"""")
        return regex.find(line)?.groupValues?.get(1)
    }

    private fun parseDirectiveOption(line: String): Pair<String, String> {
        val afterColon = line.substringAfter(':').trim()
        val equalsIndex = afterColon.indexOf('=')
        return if (equalsIndex == -1) {
            afterColon to ""
        } else {
            val key = afterColon.substring(0, equalsIndex).trim()
            var value = afterColon.substring(equalsIndex + 1).trim()
            if (value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length - 1)
            }
            key to value
        }
    }
}
