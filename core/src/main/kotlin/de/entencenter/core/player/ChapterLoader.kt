package de.entencenter.core.player

import android.content.Context
import android.net.Uri
import de.entencenter.core.data.model.Chapter
import de.entencenter.core.data.model.PlaybackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader

class ChapterLoader(private val context: Context) {

    /**
     * Lädt alle Kapitel für ein [PlaybackItem].
     *
     * Quellen in dieser Priorität:
     * 1. optionale externe Metadaten (JSON-String), falls übergeben
     * 2. nebenliegende Kapiteldatei neben der Mediendatei (.chapters.json, .chapters.vtt, .vtt, .chapters)
     *
     * Gibt eine leere Liste zurück, wenn keine Kapitel gefunden werden.
     */
    suspend fun loadChapters(
        item: PlaybackItem,
        externalMetadata: String? = null
    ): List<Chapter> = withContext(Dispatchers.Default) {
        if (externalMetadata.isNotBlank()) {
            parseJsonChaptersString(externalMetadata)
        } else {
            externalChaptersForItem(item)
        }
    }

    /**
     * Beobachtbarer Fluss der Kapitel für ein [PlaybackItem].
     */
    fun observeChapters(
        item: PlaybackItem,
        externalMetadata: String? = null
    ): Flow<List<Chapter>> = flow {
        emit(loadChapters(item, externalMetadata))
    }

    private fun externalChaptersForItem(item: PlaybackItem): List<Chapter> {
        val uri = Uri.parse(item.uri)
        if (uri.scheme != "file") return emptyList()

        val file = File(uri.path)
        if (!file.exists() || !file.isFile) return emptyList()

        val parent = file.parentFile
        val baseName = file.nameWithoutExtension

        val candidates = listOf(
            File(parent, "$baseName.chapters.json"),
            File(parent, "$baseName.chapters.vtt"),
            File(parent, "$baseName.vtt"),
            File(parent, "$baseName.chapters")
        )

        for (candidate in candidates) {
            if (candidate.exists() && candidate.isFile) {
                return when (candidate.extension) {
                    "json" -> parseJsonChapters(candidate)
                    "vtt" -> parseVttChapters(candidate)
                    else -> parseTextChapters(candidate)
                }
            }
        }
        return emptyList()
    }

    private fun parseJsonChapters(file: File): List<Chapter> {
        BufferedReader(FileReader(file)).use { reader ->
            return parseJsonChaptersString(reader.readText())
        }
    }

    private fun parseJsonChaptersString(json: String): List<Chapter> {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) return emptyList()

            val chapters = mutableListOf<Chapter>()
            when {
                trimmed.startsWith("[") -> {
                    val array = org.json.JSONArray(trimmed)
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        chapters.add(chapterFromJsonObject(obj))
                    }
                }
                trimmed.startsWith("{") -> {
                    val obj = org.json.JSONObject(trimmed)
                    if (obj.has("chapters") && !obj.isNull("chapters")) {
                        val value = obj.get("chapters")
                        if (value is org.json.JSONArray) {
                            for (i in 0 until value.length()) {
                                chapters.add(chapterFromJsonObject(value.getJSONObject(i)))
                            }
                        }
                    } else {
                        chapters.add(chapterFromJsonObject(obj))
                    }
                }
                else -> emptyList()
            }
            chapters
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun chapterFromJsonObject(obj: org.json.JSONObject): Chapter {
        val id = obj.optString("id", java.util.UUID.randomUUID().toString())
        val title = obj.optString("title", "Kapitel")
        val startMs = obj.optLong("startTimeMs", 0L)
        val endMs: Long? = if (obj.has("endTimeMs") && !obj.isNull("endTimeMs")) {
            obj.optLong("endTimeMs")
        } else {
            null
        }
        return Chapter(
            id = id,
            title = title,
            startTimeMs = startMs,
            endTimeMs = endMs
        )
    }

    private fun parseVttChapters(file: File): List<Chapter> {
        BufferedReader(FileReader(file)).use { reader ->
            val chapters = mutableListOf<Chapter>()
            var idCounter = 0
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                val trimmed = line?.trim() ?: continue
                if (trimmed.isEmpty() || trimmed.equals("WEBVTT", ignoreCase = true) || trimmed.startsWith("NOTE")) {
                    continue
                }

                if (trimmed.contains("-->")) {
                    val parts = trimmed.split("-->").map { it.trim() }
                    if (parts.size >= 2) {
                        val start = parseVttTimestamp(parts[0])
                        val end = parseVttTimestamp(parts[1])
                        val title = reader.readLine()?.trim() ?: "Kapitel ${++idCounter}"
                        chapters.add(
                            Chapter(
                                id = "vtt-$idCounter",
                                title = title,
                                startTimeMs = start,
                                endTimeMs = end
                            )
                        )
                        idCounter++
                    }
                }
            }
            return chapters
        }
    }

    private fun parseVttTimestamp(timestamp: String): Long {
        val cleaned = timestamp.trim()
        val parts = cleaned.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: 0L
                val m = parts[1].toLongOrNull() ?: 0L
                val sMs = parts[2]
                val sMsParts = sMs.split(".".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                val s = sMsParts.firstOrNull()?.toLongOrNull() ?: 0L
                val ms = sMsParts.getOrNull(1)?.toLongOrNull() ?: 0L
                h * 3600000 + m * 60000 + s * 1000 + ms
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: 0L
                val sMsParts = parts[1].split(".".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                val s = sMsParts.firstOrNull()?.toLongOrNull() ?: 0L
                val ms = sMsParts.getOrNull(1)?.toLongOrNull() ?: 0L
                m * 60000 + s * 1000 + ms
            }
            1 -> {
                val sMsParts = parts[0].split(".".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                val s = sMsParts.firstOrNull()?.toLongOrNull() ?: 0L
                val ms = sMsParts.getOrNull(1)?.toLongOrNull() ?: 0L
                s * 1000 + ms
            }
            else -> 0L
        }
    }

    private fun parseTextChapters(file: File): List<Chapter> {
        BufferedReader(FileReader(file)).use { reader ->
            val chapters = mutableListOf<Chapter>()
            var idCounter = 0
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                val trimmed = line?.trim() ?: continue
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

                val index = trimmed.indexOfFirst { it == ' ' || it == '\t' }
                val startMs: Long
                val title: String
                if (index == -1) {
                    startMs = trimmed.toLongOrNull() ?: 0L
                    title = "Kapitel ${++idCounter}"
                } else {
                    val timePart = trimmed.substring(0, index).trim()
                    title = trimmed.substring(index + 1).trim().ifEmpty { "Kapitel ${++idCounter}" }
                    startMs = when {
                        timePart.contains(":") -> parseVttTimestamp(timePart)
                        else -> timePart.toLongOrNull() ?: 0L
                    }
                }
                chapters.add(
                    Chapter(
                        id = "text-$idCounter",
                        title = title,
                        startTimeMs = startMs,
                        endTimeMs = null
                    )
                )
                idCounter++
            }
            return chapters
        }
    }
}
