package de.entencenter.core.data.audio

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.regex.Pattern

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class ParsedLyrics(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val offsetMs: Long = 0,
    val lines: List<LyricLine> = emptyList()
)

object LyricsParser {

    private val timestampPattern = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
    private val tagPattern = Pattern.compile("\\[([a-zA-Z]+):(.*)\\]")

    fun parse(input: String): ParsedLyrics {
        val rawLines = input.lines().toList()

        var offsetMs = 0L
        rawLines.forEach { raw ->
            val line = raw.trim()
            val tagMatcher = tagPattern.matcher(line)
            if (tagMatcher.matches()) {
                val key = tagMatcher.group(1).lowercase()
                if (key == "offset") {
                    offsetMs = parseOffset(tagMatcher.group(2).trim())
                }
            }
        }

        var title: String? = null
        var artist: String? = null
        var album: String? = null
        val tempLines = mutableListOf<Pair<Long, String>>()

        rawLines.forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach

            val tagMatcher = tagPattern.matcher(line)
            if (tagMatcher.matches()) {
                val key = tagMatcher.group(1).lowercase()
                val value = tagMatcher.group(2).trim()
                when (key) {
                    "ti" -> title = value
                    "ar" -> artist = value
                    "al" -> album = value
                }
                return@forEach
            }

            var remaining = line
            val timestamps = mutableListOf<Long>()

            while (true) {
                val matcher = timestampPattern.matcher(remaining)
                if (!matcher.find() || matcher.start() != 0) break

                val minutes = matcher.group(1).toInt()
                val seconds = matcher.group(2).toInt()
                val millisPart = matcher.group(3)
                val millis = if (millisPart.isNullOrBlank()) 0 else millisPart.padEnd(3, '0').substring(0, 3).toInt()

                val totalMs = minutes.toLong() * 60 * 1000 + seconds.toLong() * 1000 + millis + offsetMs
                timestamps.add(totalMs)

                remaining = remaining.substring(matcher.end())
            }

            if (timestamps.isEmpty()) return@forEach

            val text = remaining.trim()
            if (text.isEmpty()) return@forEach

            timestamps.forEach { tempLines.add(it to text) }
        }

        val sorted = tempLines.distinctBy { it.first }.sortedBy { it.first }
        return ParsedLyrics(
            title = title,
            artist = artist,
            album = album,
            offsetMs = offsetMs,
            lines = sorted.map { LyricLine(it.first, it.second) }
        )
    }

    fun parse(inputStream: InputStream): ParsedLyrics {
        inputStream.use { stream ->
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                return parse(reader.readText())
            }
        }
    }

    fun findCurrentLine(lyrics: ParsedLyrics, positionMs: Long): LyricLine? {
        val lines = lyrics.lines
        if (lines.isEmpty()) return null

        var low = 0
        var high = lines.size - 1
        var result: Int? = null

        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return result?.let { lines[it] }
    }

    fun findCurrentLineIndex(lyrics: ParsedLyrics, positionMs: Long): Int {
        val lines = lyrics.lines
        if (lines.isEmpty()) return -1

        var low = 0
        var high = lines.size - 1
        var result = -1

        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return result
    }

    fun findNextLine(lyrics: ParsedLyrics, positionMs: Long): LyricLine? {
        val index = findCurrentLineIndex(lyrics, positionMs)
        return if (index + 1 < lyrics.lines.size) lyrics.lines[index + 1] else null
    }

    private fun parseOffset(value: String): Long {
        var text = value.trim()
        var sign = 1L
        if (text.startsWith("+")) {
            text = text.substring(1)
        } else if (text.startsWith("-")) {
            sign = -1L
            text = text.substring(1)
        }
        return sign * (text.toLongOrNull() ?: 0L)
    }
}
