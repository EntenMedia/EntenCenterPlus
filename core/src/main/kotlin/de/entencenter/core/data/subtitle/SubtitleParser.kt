package de.entencenter.core.data.subtitle

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.nio.charset.Charsets
import java.util.regex.Regex

/**
 * Ein einzelner Untertitel-Eintrag (Cue) mit Startzeit, Endzeit und Text.
 */
data class SubtitleCue(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String,
    val lines: List<String> = emptyList()
)

/**
 * Erkanntes Untertitel-Format.
 */
enum class SubtitleFormat {
    SRT, VTT, UNKNOWN
}

/**
 * Parser für SRT- und VTT-Untertiteldateien.
 *
 * Der Parser arbeitet mit [String] oder [InputStream] und kann daher auch Inhalte
 * verarbeiten, die aus dem Netzwerk stammen (z. B. heruntergeladene Untertiteldateien
 * oder Online-Subtitel-Quellen). Defekte Blöcke werden übersprungen, ohne dass der
 * gesamte Vorgang abbricht.
 */
class SubtitleParser private constructor(
    private val stripHtmlTags: Boolean = false
) {

    companion object {
        @JvmStatic
        fun parse(text: String): List<SubtitleCue> = SubtitleParser().parseText(text)

        @JvmStatic
        fun parse(stream: InputStream, charset: Charset = Charsets.UTF_8): List<SubtitleCue> {
            return stream.bufferedReader().use { reader ->
                SubtitleParser().parseText(reader.readText())
            }
        }

        @JvmStatic
        suspend fun parseUrl(url: String): List<SubtitleCue> {
            return withContext(Dispatchers.IO) {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.inputStream.use { inputStream ->
                    parse(inputStream, Charsets.UTF_8)
                }
            }
        }

        @JvmStatic
        fun detectFormat(text: String): SubtitleFormat {
            val trimmed = text.trimStart()
            if (trimmed.startsWith("WEBVTT", ignoreCase = true)) {
                return SubtitleFormat.VTT
            }
            val lines = trimmed.lines()
            if (lines.hasNext()) {
                val first = lines.next().trim()
                if (first.matches(Regex("""^\d+$""")) && lines.hasNext()) {
                    val second = lines.next().trim()
                    if (second.contains("-->") && Regex("""\d{2}:\d{2}:\d{2}[,.]\d{3}""").find(second) != null) {
                        return SubtitleFormat.SRT
                    }
                }
            }
            return SubtitleFormat.UNKNOWN
        }
    }

    private fun parseText(text: String): List<SubtitleCue> {
        if (text.isBlank()) return emptyList()
        return when (detectFormat(text)) {
            SubtitleFormat.SRT -> parseSrt(text)
            SubtitleFormat.VTT -> parseVtt(text)
            SubtitleFormat.UNKNOWN -> emptyList()
        }
    }

    private fun parseSrt(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val allLines = text.lines().toMutableList()
        var i = 0

        while (i < allLines.size) {
            val line = allLines[i].trim()
            if (line.isBlank()) {
                i++
                continue
            }

            var timingLine = line
            // Optional: Index-Zeile (nur Ziffern)
            if (line.matches(Regex("""^\d+$"""))) {
                i++
                if (i >= allLines.size) break
                timingLine = allLines[i].trim()
            }

            if (!timingLine.contains("-->")) {
                i++
                continue
            }

            val timingMatch = Regex("""(\d{2}:\d{2}:\d{2}[,.]\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}[,.]\d{3})""").find(timingLine)
            if (timingMatch == null) {
                i++
                continue
            }

            val startMs = parseSrtTimestamp(timingMatch.groupValues[1])
            if (startMs == null) {
                i++
                continue
            }
            val endMs = parseSrtTimestamp(timingMatch.groupValues[2])
            if (endMs == null) {
                i++
                continue
            }

            i++ // über Zeitstempel-Zeile

            val textLines = mutableListOf<String>()
            while (i < allLines.size && allLines[i].isNotBlank()) {
                textLines.add(allLines[i].trim())
                i++
            }

            if (textLines.isNotEmpty()) {
                val fullText = textLines.joinToString("\n")
                cues.add(
                    SubtitleCue(
                        startTimeMs = startMs,
                        endTimeMs = endMs,
                        text = if (stripHtmlTags) stripHtml(fullText) else fullText,
                        lines = textLines
                    )
                )
            }
        }

        return cues
    }

    private fun parseVtt(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val allLines = text.lines().toMutableList()
        var i = 0

        // WEBVTT-Header überspringen (alle nicht-leeren Zeilen bis zur ersten leeren Zeile)
        while (i < allLines.size && allLines[i].isNotBlank()) {
            i++
        }
        // Leere Zeile nach Header überspringen, falls vorhanden
        if (i < allLines.size && allLines[i].isBlank()) {
            i++
        }

        while (i < allLines.size) {
            val line = allLines[i].trim()
            if (line.isBlank()) {
                i++
                continue
            }

            var timingLine = line
            // Optional: Cue-Kennung, wenn die nächste Zeile den Zeitstempel enthält
            if (i + 1 < allLines.size && allLines[i + 1].trim().contains("-->")) {
                timingLine = allLines[i + 1].trim()
                i++ // Kennung überspringen
            }

            if (!timingLine.contains("-->")) {
                i++
                continue
            }

            val timingMatch = Regex("""(\d{2}:\d{2}:\d{2}\.\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}\.\d{3})""").find(timingLine)
            if (timingMatch == null) {
                i++
                continue
            }

            val startMs = parseVttTimestamp(timingMatch.groupValues[1])
            if (startMs == null) {
                i++
                continue
            }
            val endMs = parseVttTimestamp(timingMatch.groupValues[2])
            if (endMs == null) {
                i++
                continue
            }

            i++ // über Zeitstempel-Zeile

            val textLines = mutableListOf<String>()
            while (i < allLines.size && allLines[i].isNotBlank()) {
                textLines.add(allLines[i].trim())
                i++
            }

            if (textLines.isNotEmpty()) {
                val fullText = textLines.joinToString("\n")
                cues.add(
                    SubtitleCue(
                        startTimeMs = startMs,
                        endTimeMs = endMs,
                        text = if (stripHtmlTags) stripHtml(fullText) else fullText,
                        lines = textLines
                    )
                )
            }
        }

        return cues
    }

    private fun parseSrtTimestamp(ts: String): Long? {
        return try {
            val parts = ts.split(Regex("[,:]"))
            if (parts.size != 4) return null
            val h = parts[0].toInt()
            val m = parts[1].toInt()
            val s = parts[2].toInt()
            val ms = parts[3].toInt()
            ((h * 60 + m) * 60 + s) * 1000 + ms
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun parseVttTimestamp(ts: String): Long? {
        return try {
            val parts = ts.split(":")
            if (parts.size != 3) return null
            val h = parts[0].toInt()
            val m = parts[1].toInt()
            val secMs = parts[2].split(".")
            if (secMs.size != 2) return null
            val s = secMs[0].toInt()
            val ms = secMs[1].toInt()
            ((h * 60 + m) * 60 + s) * 1000 + ms
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun stripHtml(text: String): String {
        return text
            .replace(Regex("<[^>]*>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
    }
}
