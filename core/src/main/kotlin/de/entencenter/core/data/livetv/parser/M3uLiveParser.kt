package de.entencenter.core.data.livetv.parser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.util.regex.Pattern

/**
 * Ergebnis des M3U-Parsings.
 */
data class M3uParseResult(
    val entries: List<M3uEntry>,
    val xmltvUrl: String?,
    val warningCount: Int,
    val warnings: List<String>
)

/**
 * Ein einzelner, aus einer M3U-Playlist extrahierter Live-Stream-Eintrag.
 */
data class M3uEntry(
    val id: String,
    val name: String,
    val logoUrl: String?,
    val groupTitle: String?,
    val tvgId: String?,
    val tvgName: String?,
    val streamUrl: String,
    val httpHeaders: Map<String, String>,
    val drmScheme: String?,
    val drmLicenseUrl: String?,
    val isDuplicate: Boolean,
    val lineNumber: Int
)

object M3uLiveParser {

    private const val EXT_M3U = "#EXTM3U"
    private const val EXT_INF = "#EXTINF"
    private const val EXT_VLC_OPT = "#EXTVLCOPT"
    private const val KODI_PROP = "#KODIPROP"

    private val quotedAttributePattern = Pattern.compile("([a-zA-Z0-9_.:-]+)=\"([^\"]*)\"")
    private val kodiPropPattern = Pattern.compile("([^=]+)=(.*)")

    private data class ExtInf(
        val duration: Int,
        val title: String,
        val tvgId: String?,
        val tvgName: String?,
        val tvgLogo: String?,
        val groupTitle: String?,
        val rawAttributes: Map<String, String>
    )

    /**
     * Parsed einen M3U-Stream speicherschonend als [Flow].
     * Jeder gültige Eintrag wird einzeln emittiert. Fehlerhafte Zeilen werden übersprungen.
     */
    fun parseFlow(inputStream: InputStream): Flow<M3uEntry> = flow {
        val reader = BufferedReader(InputStreamReader(inputStream, Charset.forName("UTF-8")))
        var xmltvUrl: String? = null
        var currentExtInf: ExtInf? = null
        val pendingOptions = mutableMapOf<String, String>()
        val pendingKodi = mutableMapOf<String, String>()
        val seenUrls = mutableSetOf<String>()
        val seenTvgIds = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        var lineNumber = 0
        var bomHandled = false

        reader.use { br ->
            var line: String?
            while (br.readLine().also { line = it } != null) {
                lineNumber++
                var raw = line.trim()
                if (!bomHandled) {
                    bomHandled = true
                    if (raw.startsWith("\uFEFF")) {
                        raw = raw.substring(1)
                    }
                }
                if (raw.isEmpty()) continue

                when {
                    raw.startsWith(EXT_M3U) -> {
                        xmltvUrl = extractUrlTvg(raw)
                        pendingOptions.clear()
                        pendingKodi.clear()
                    }

                    raw.startsWith(EXT_INF) -> {
                        currentExtInf = try {
                            parseExtInf(raw)
                        } catch (e: Exception) {
                            warnings.add("Zeile $lineNumber: Ungültige #EXTINF-Zeile übersprungen (${e.message})")
                            null
                        }
                    }

                    raw.startsWith(EXT_VLC_OPT) -> {
                        val content = raw.substringAfter(EXT_VLC_OPT).trim()
                        if (content.startsWith(":")) {
                            val opt = content.substring(1).trim()
                            val eqIndex = opt.indexOf('=')
                            if (eqIndex > 0) {
                                pendingOptions[opt.substring(0, eqIndex).trim()] = opt.substring(eqIndex + 1).trim()
                            }
                        }
                    }

                    raw.startsWith(KODI_PROP) -> {
                        val content = raw.substringAfter(KODI_PROP).trim()
                        val matchResult = kodiPropPattern.matcher(content)
                        if (matchResult.matches()) {
                            pendingKodi[matchResult.group(1).trim()] = matchResult.group(2).trim()
                        }
                    }

                    else -> {
                        val streamUrl = raw
                        val entry = buildEntry(
                            lineNumber = lineNumber,
                            extInf = currentExtInf,
                            streamUrl = streamUrl,
                            xmltvUrl = xmltvUrl,
                            pendingOptions = pendingOptions.toMap(),
                            pendingKodi = pendingKodi.toMap(),
                            seenUrls = seenUrls,
                            seenTvgIds = seenTvgIds,
                            warnings = warnings
                        )
                        if (entry != null) {
                            emit(entry)
                        }
                        currentExtInf = null
                        pendingOptions.clear()
                        pendingKodi.clear()
                    }
                }
            }
        }
    }.flowOn(Dispatchers.Default)

    /**
     * Parsed einen M3U-Stream vollständig und gibt das Ergebnis zurück.
     * Geeignet für Playlisten mit bis zu mehreren zehntausend Einträgen.
     */
    suspend fun parse(inputStream: InputStream): M3uParseResult = withContext(Dispatchers.Default) {
        val entries = mutableListOf<M3uEntry>()
        var xmltvUrl: String? = null
        var currentExtInf: ExtInf? = null
        val pendingOptions = mutableMapOf<String, String>()
        val pendingKodi = mutableMapOf<String, String>()
        val seenUrls = mutableSetOf<String>()
        val seenTvgIds = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        var lineNumber = 0
        var bomHandled = false

        BufferedReader(InputStreamReader(inputStream, Charset.forName("UTF-8"))).use { br ->
            var line: String?
            while (br.readLine().also { line = it } != null) {
                lineNumber++
                var raw = line.trim()
                if (!bomHandled) {
                    bomHandled = true
                    if (raw.startsWith("\uFEFF")) {
                        raw = raw.substring(1)
                    }
                }
                if (raw.isEmpty()) continue

                when {
                    raw.startsWith(EXT_M3U) -> {
                        xmltvUrl = extractUrlTvg(raw)
                        pendingOptions.clear()
                        pendingKodi.clear()
                    }

                    raw.startsWith(EXT_INF) -> {
                        currentExtInf = try {
                            parseExtInf(raw)
                        } catch (e: Exception) {
                            warnings.add("Zeile $lineNumber: Ungültige #EXTINF-Zeile übersprungen (${e.message})")
                            null
                        }
                    }

                    raw.startsWith(EXT_VLC_OPT) -> {
                        val content = raw.substringAfter(EXT_VLC_OPT).trim()
                        if (content.startsWith(":")) {
                            val opt = content.substring(1).trim()
                            val eqIndex = opt.indexOf('=')
                            if (eqIndex > 0) {
                                pendingOptions[opt.substring(0, eqIndex).trim()] = opt.substring(eqIndex + 1).trim()
                            }
                        }
                    }

                    raw.startsWith(KODI_PROP) -> {
                        val content = raw.substringAfter(KODI_PROP).trim()
                        val matchResult = kodiPropPattern.matcher(content)
                        if (matchResult.matches()) {
                            pendingKodi[matchResult.group(1).trim()] = matchResult.group(2).trim()
                        }
                    }

                    else -> {
                        val streamUrl = raw
                        val entry = buildEntry(
                            lineNumber = lineNumber,
                            extInf = currentExtInf,
                            streamUrl = streamUrl,
                            xmltvUrl = xmltvUrl,
                            pendingOptions = pendingOptions.toMap(),
                            pendingKodi = pendingKodi.toMap(),
                            seenUrls = seenUrls,
                            seenTvgIds = seenTvgIds,
                            warnings = warnings
                        )
                        if (entry != null) {
                            entries.add(entry)
                        }
                        currentExtInf = null
                        pendingOptions.clear()
                        pendingKodi.clear()
                    }
                }
            }
        }

        M3uParseResult(
            entries = entries.toList(),
            xmltvUrl = xmltvUrl,
            warningCount = warnings.size,
            warnings = warnings
        )
    }

    private fun parseExtInf(line: String): ExtInf {
        val content = line.substringAfter(EXT_INF).trim()
        val commaIndex = content.lastIndexOf(',')
        val title = if (commaIndex >= 0) content.substring(commaIndex + 1).trim() else content.trim()
        val attrPart = if (commaIndex >= 0) content.substring(0, commaIndex) else content

        var duration = -1
        val firstSpace = attrPart.indexOf(' ')
        if (firstSpace >= 0) {
            duration = attrPart.substring(0, firstSpace).trim().toIntOrNull() ?: -1
        } else {
            duration = attrPart.trim().toIntOrNull() ?: -1
        }

        val attributes = mutableMapOf<String, String>()
        val matcher = quotedAttributePattern.matcher(attrPart)
        while (matcher.find()) {
            attributes[matcher.group(1)] = matcher.group(2)
        }

        return ExtInf(
            duration = duration,
            title = title,
            tvgId = attributes["tvg-id"],
            tvgName = attributes["tvg-name"],
            tvgLogo = attributes["tvg-logo"],
            groupTitle = attributes["group-title"],
            rawAttributes = attributes.toMap()
        )
    }

    private fun extractUrlTvg(line: String): String? {
        val matcher = quotedAttributePattern.matcher(line)
        while (matcher.find()) {
            val key = matcher.group(1)
            if (key.equals("url-tvg", ignoreCase = true) || key.equals("x-tvg-url", ignoreCase = true)) {
                return matcher.group(2)
            }
        }
        return null
    }

    private fun buildEntry(
        lineNumber: Int,
        extInf: ExtInf?,
        streamUrl: String,
        xmltvUrl: String?,
        pendingOptions: Map<String, String>,
        pendingKodi: Map<String, String>,
        seenUrls: MutableSet<String>,
        seenTvgIds: MutableSet<String>,
        warnings: MutableList<String>
    ): M3uEntry? {
        if (streamUrl.isBlank()) return null

        val isDuplicateUrl = !seenUrls.add(streamUrl)
        val tvgId = extInf?.tvgId
        val isDuplicateTvg = tvgId != null && !seenTvgIds.add(tvgId)
        val isDuplicate = isDuplicateUrl || isDuplicateTvg

        if (isDuplicate) {
            warnings.add("Zeile $lineNumber: Doppelte Einträge erkannt ($streamUrl)")
        }

        val name = extInf?.title.takeIf { it.isNotEmpty() }
            ?: streamUrl.substringAfterLast('/').takeIf { it.isNotEmpty() }
            ?: streamUrl

        val id = tvgId
            ?: extInf?.tvgName
            ?: extInf?.title.takeIf { it.isNotEmpty() }
            ?: streamUrl

        val httpHeaders = mutableMapOf<String, String>()
        pendingOptions.forEach { (key, value) ->
            val
