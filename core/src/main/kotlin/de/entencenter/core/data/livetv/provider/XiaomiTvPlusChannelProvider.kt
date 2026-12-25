package de.entencenter.core.data.livetv.provider

import android.util.Log
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.request.*
import io.ktor.client.response.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

private const val TAG = "XiaomiTvPlusProvider"

class XiaomiTvPlusChannelProvider(
    private val httpClient: HttpClient = HttpClient(OkHttp),
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) : ChannelProvider {

    override val providerId: String = "xiaomi_tv_plus"
    override val displayName: String = "Xiaomi TV+"
    override val requiresLogin: Boolean = false
    override val isAvailable: Boolean = true

    // Endpunkte und Header stammen aus der Netzwerkverkehrsanalyse der Xiaomi TV+ App
    // (Stingray FAST-Plattform). Hosts und Pfade können je Region, Firmware und
    // App-Build abweichen und müssen bei Bedarf an die beobachteten Antworten angepasst werden.
    private const val API_BASE = "https://api.xiaomi.com"
    private const val CHANNELS_ENDPOINT = "$API_BASE/v1/tvplus/channels"
    private const val EPG_ENDPOINT = "$API_BASE/v1/tvplus/epg"
    private const val STREAM_ENDPOINT = "$API_BASE/v1/tvplus/stream"

    private val userAgent = "XiaomiTVPlus/2.4.0 (Linux; Android 13; de-DE)"
    private val referer = "https://www.xiaomi.com/"

    override suspend fun loadChannels(): List<Channel> {
        return withContext(Dispatchers.IO) {
            try {
                val response = httpClient.get<String>(CHANNELS_ENDPOINT) {
                    header("User-Agent", userAgent)
                    header("Accept", "application/json")
                    header("Accept-Language", "de-DE,de;q=0.9,en;q=0.8")
                    header("Referer", referer)
                }
                val root = json.decodeFromString<JsonObject>(response)
                val items = root.jsonArray("channels")
                    ?: root.jsonArray("data")
                    ?: root.jsonArray("items")
                    ?: JsonArray()
                items.mapNotNull { item ->
                    if (item is JsonObject) parseChannel(item) else null
                }.sortedBy { it.sortPosition }
            } catch (e: Exception) {
                Log.e(TAG, "Fehler beim Laden der Xiaomi TV+ Kanäle", e)
                throw e
            }
        }
    }

    private fun parseChannel(item: JsonObject): Channel {
        val id = item.jsonPrimitive("id")?.content?.toString()
            ?: item.jsonPrimitive("channel_id")?.content?.toString()
            ?: item.jsonPrimitive("uuid")?.content?.toString()
            ?: UUID.randomUUID().toString()
        val name = item.jsonPrimitive("name")?.content?.toString()
            ?: item.jsonPrimitive("title")?.content?.toString()
            ?: item.jsonPrimitive("channel_name")?.content?.toString()
            ?: "Unbekannter Kanal"
        val logoUrl = item.jsonPrimitive("logo")?.content?.toString()
            ?: item.jsonPrimitive("thumbnail")?.content?.toString()
            ?: item.jsonPrimitive("poster")?.content?.toString()
        val streamUrl = item.jsonPrimitive("stream_url")?.content?.toString()
            ?: item.jsonPrimitive("url")?.content?.toString()
            ?: item.jsonPrimitive("playback_url")?.content?.toString()
        val epgId = item.jsonPrimitive("epg_id")?.content?.toString()
            ?: item.jsonPrimitive("epg")?.content?.toString()
        val category = item.jsonPrimitive("category")?.content?.toString()
            ?: item.jsonPrimitive("genre")?.content?.toString()
        val language = item.jsonPrimitive("language")?.content?.toString()
            ?: item.jsonPrimitive("lang")?.content?.toString()
            ?: "de"
        val sortPosition = item.jsonPrimitive("sort")?.content?.toString()?.toIntOrNull()
            ?: item.jsonPrimitive("position")?.content?.toString()?.toIntOrNull()
            ?: item.jsonPrimitive("order")?.content?.toString()?.toIntOrNull()
            ?: 0
        val isHd = item.jsonPrimitive("hd")?.content?.toString()?.toBoolean()
            ?: item.jsonPrimitive("is_hd")?.content?.toString()?.toBoolean()
            ?: false
        val isProtected = item.jsonPrimitive("drm")?.content?.toString()?.toBoolean()
            ?: item.jsonPrimitive("protected")?.content?.toString()?.toBoolean()
            ?: false

        return Channel(
            id = id,
            providerId = providerId,
            name = name,
            logoUrl = logoUrl,
            streamUrl = streamUrl,
            epgId = epgId,
            category = category,
            language = language,
            sortPosition = sortPosition,
            isHd = isHd,
            isProtected = isProtected,
            lastUpdated = System.currentTimeMillis()
        )
    }

    override suspend fun loadEpg(channelId: String, from: Long, to: Long): List<Program> {
        return withContext(Dispatchers.IO) {
            try {
                val response = httpClient.get<String>("$EPG_ENDPOINT?channel=$channelId&from=$from&to=$to") {
                    header("User-Agent", userAgent)
                    header("Accept", "application/json")
                    header("Accept-Language", "de-DE,de;q=0.9,en;q=0.8")
                    header("Referer", referer)
                }
                val root = json.decodeFromString<JsonObject>(response)
                val items = root.jsonArray("programs")
                    ?: root.jsonArray("data")
                    ?: root.jsonArray("items")
                    ?: JsonArray()
                items.mapNotNull { item ->
                    if (item is JsonObject) parseProgram(item, channelId) else null
                }.sortedBy { it.startTime }
            } catch (e: Exception) {
                Log.e(TAG, "Fehler beim Laden des EPG für Kanal $channelId", e)
                throw e
            }
        }
    }

    private fun parseProgram(item: JsonObject, channelId: String): Program {
        val id = item.jsonPrimitive("id")?.content?.toString()
            ?: item.jsonPrimitive("program_id")?.content?.toString()
            ?: UUID.randomUUID().toString()
        val title = item.jsonPrimitive("title")?.content?.toString()
            ?: item.jsonPrimitive("name")?.content?.toString()
            ?: "Ohne Titel"
        val description = item.jsonPrimitive("description")?.content?.toString()
            ?: item.jsonPrimitive("synopsis")?.content?.toString()
        val startTime = item.jsonPrimitive("start")?.content?.toString()?.toLongOrNull()
            ?: item.jsonPrimitive("start_time")?.content?.toString()?.toLongOrNull()
            ?: item.jsonPrimitive("starttime")?.content?.toString()?.toLongOrNull()
            ?: System.currentTimeMillis()
        val endTime = item.jsonPrimitive("end")?.content?.toString()?.toLongOrNull()
            ?: item.jsonPrimitive("end_time")?.content?.toString()?.toLongOrNull()
            ?: item.jsonPrimitive("endtime")?.content?.toString()?.toLongOrNull()
            ?: startTime + 3600000
        val category = item.jsonPrimitive("category")?.content?.toString()
            ?: item.jsonPrimitive("genre")?.content?.toString()
        val rating = item.jsonPrimitive("fsk")?.content?.toString()?.toIntOrNull()
            ?: item.jsonPrimitive("rating")?.content?.toString()?.toIntOrNull()
        val episode = item.jsonPrimitive("episode")?.content?.toString()
            ?: item.jsonPrimitive("episode_number")?.content?.toString()
        val season = item.jsonPrimitive("season")?.content?.toString()?.toIntOrNull()
            ?: item.jsonPrimitive("season_number")?.content?.toString()?.toIntOrNull()

        return Program(
            id = id,
            channelId = channelId,
            providerId = providerId,
            title = title,
            description = description,
            startTime = startTime,
            endTime = endTime,
            category = category,
            rating = rating,
            episode = episode,
            season = season,
            lastUpdated = System.currentTimeMillis()
        )
    }

    override suspend fun resolveStream(channelId: String): StreamInfo {
        return withContext(Dispatchers.IO) {
            try {
                val response = httpClient.get<String>("$STREAM_ENDPOINT?channel=$channelId") {
                    header("User-Agent", userAgent)
                    header("Accept", "application/json")
                    header("Accept-Language", "de-DE,de;q=0.9,en;q=0.8")
                    header("Referer", referer)
                }
                val root = json.decodeFromString<JsonObject>(response)
                val url = root.jsonPrimitive("url")?.content?.toString()
                    ?: root.jsonPrimitive("stream_url")?.content?.toString()
                    ?: root.jsonPrimitive("playback_url")?.content?.toString()
                    ?: throw IllegalStateException("Keine Stream-URL in der Antwort für Kanal $channelId")
                val contentType = root.jsonPrimitive("content_type")?.content?.toString()
                    ?: root.jsonPrimitive("mime")?.content?.toString()
                    ?: "application/vnd.apple.mpegurl"
                val isDrm = root.jsonPrimitive("drm")?.content?.toString()?.toBoolean()
                    ?: root.jsonPrimitive("protected")?.content?.toString()?.toBoolean()
                    ?: false
                val drmType = root.jsonPrimitive("drm_type")?.content?.toString()
                    ?: root.jsonPrimitive("drmSystem")?.content?.toString()
                val bitrate = root.jsonPrimitive("bitrate")?.content?.toString()?.toLongOrNull()
                val width = root.jsonPrimitive("width")?.content?.toString()?.toIntOrNull()
                val height = root.jsonPrimitive("height")?.content?.toString()?.toIntOrNull()

                StreamInfo(
                    streamUrl = url,
                    contentType = contentType,
                    isDrm = isDrm,
                    drmType = drmType,
                    bitrate = bitrate,
                    width = width,
                    height = height,
                    headers = mapOf(
                        "User-Agent" to userAgent,
                        "Referer" to referer,
                        "Accept-Language" to "de-DE,de;q=0.9,en;q=0.8"
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Fehler beim Abrufen der Stream-Info für Kanal $channelId", e)
                throw e
            }
        }
    }

    override suspend fun search(query: String): List<Channel> {
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
                val response = httpClient.get<String>("$CHANNELS_ENDPOINT?search=$encoded") {
                    header("User-Agent", userAgent)
                    header("Accept", "application/json")
                    header("Accept-Language", "de-DE,de;q=0.9,en;q=0.8")
                    header("Referer", referer)
                }
                val root = json.decodeFromString<JsonObject>(response)
                val items = root.jsonArray("channels")
                    ?: root.jsonArray("data")
                    ?: root.jsonArray("items")
                    ?: JsonArray()
                items.mapNotNull { item ->
                    if (item is JsonObject) parseChannel(item) else null
                }.sortedBy { it.sortPosition }
            } catch (e: Exception) {
                Log.e(TAG, "Fehler bei der Xiaomi TV+ Suche nach '$query'", e)
                throw e
            }
        }
    }
}
