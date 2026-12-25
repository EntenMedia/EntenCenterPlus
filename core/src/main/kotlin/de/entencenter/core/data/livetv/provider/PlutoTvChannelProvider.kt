package de.entencenter.core.data.livetv.provider

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.model.StreamType
import io.ktor.client.*
import io.ktor.client.engine.okhttp.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.features.json.JsonFeature
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.serialization.kotlinx.json.Json as KtorJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class BootConfig(
    val clientId: String,
    val sessionToken: String,
    val deviceId: String? = null,
    val deviceMake: String? = null,
    val deviceModel: String? = null,
    val deviceType: String? = null,
    val deviceVersion: String? = null,
    val appName: String? = null,
    val appVersion: String? = null,
    val userId: String? = null
)

class PlutoTvChannelProvider private constructor(
    private val httpClient: HttpClient
) : ChannelProvider {

    override val providerId: String = "pluto_tv"
    override val displayName: String = "Pluto TV Deutschland"
    override val requiresLogin: Boolean = false

    constructor() : this(
        HttpClient(OkHttp) {
            install(JsonFeature) {
                serializer = KtorJson {
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                }
            }
            defaultRequest {
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                header("Accept", "application/json, text/plain, */*")
                header("Accept-Language", "de-DE,de;q=0.9,en-US;q=0.8,en;q=0.7")
            }
        }
    )

    private const val BOOT_URL = "https://boot.pluto.tv/v4/start"
    private const val CHANNELS_URL = "https://service-channels.clusters.pluto.tv/v2/guide/channels"
    private const val COUNTRY = "DE"

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private var channelsCache: List<Channel>? = null
    private var rawChannelsCache: JsonArray? = null
    private var channelsCacheTime: Long = 0
    private val CACHE_TTL_MS: Long = TimeUnit.MINUTES.toMillis(5)

    override suspend fun loadChannels(): List<Channel> {
        return withContext(Dispatchers.IO) {
            val cached = getCachedChannels()
            if (cached.isNotEmpty()) {
                cached
            } else {
                fetchChannelsFromApi()
            }
        }
    }

    override suspend fun loadEpg(channelId: String, from: Long, to: Long): List<Program> {
        return withContext(Dispatchers.IO) {
            val raw = getRawChannelsArray()
            raw.mapNotNull { element ->
                val obj = element.jsonObject
                val cid = obj["_id"]?.jsonPrimitive?.content
                    ?: obj["id"]?.jsonPrimitive?.content
                if (cid != channelId) null@mapNotNull else {
                    parseProgramsFromElement(element, channelId)
                }
            }.flatten()
            .filter { it.startTime in from..to }
            .sortedBy { it.startTime }
        }
    }

    override suspend fun resolveStream(channelId: String): StreamInfo {
        return withContext(Dispatchers.IO) {
            val channel = getCachedChannels().firstOrNull { it.id == channelId }
                ?: fetchChannelsFromApi().firstOrNull { it.id == channelId }
                    ?: throw IllegalStateException("Kanal '$channelId' nicht gefunden")

            val streamUrl = channel.streamReference
                ?: throw IllegalStateException("Keine Stream-URL für Kanal '${channel.name}' verfügbar")

            val headers = mutableMapOf<String, String>()
            headers["User-Agent"] = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            headers["Referer"] = "https://pluto.tv/"
            headers["Origin"] = "https://pluto.tv"

            StreamInfo(
                url = streamUrl,
                type = StreamType.HLS,
                httpHeaders = headers,
                drmConfig = null,
                isRecordable = true
            )
        }
    }

    private suspend fun getCachedChannels(): List<Channel> {
        val now = System.currentTimeMillis()
        if (channelsCache != null && now - channelsCacheTime < CACHE_TTL_MS) {
            return channelsCache!!
        }
        return emptyList()
    }

    private suspend fun fetchChannelsFromApi(): List<Channel> {
        val boot = fetchBootConfig()
        val clientId = boot.clientId
        val sessionToken = boot.sessionToken

        val response: String = httpClient.get(CHANNELS_URL) {
            parameter("country", COUNTRY)
            parameter("clientID", clientId)
            parameter("sessionToken", sessionToken)
        }.bodyAsText()

        val jsonElement = json.parseToJsonElement(response)
        val array = when {
            jsonElement.isObject -> jsonElement.jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
            jsonElement.isArray -> jsonElement.jsonArray
            else -> JsonArray(emptyList())
        }

        rawChannelsCache = array
        val channels = array.mapNotNull { parseChannelElement(it) }
        channelsCache = channels.sortedBy { it.sortPosition }
        channelsCacheTime = System.currentTimeMillis()
        return channelsCache!!
    }

    private suspend fun getRawChannelsArray(): JsonArray {
        if (rawChannelsCache != null && System.currentTimeMillis() - channelsCacheTime < CACHE_TTL_MS) {
            return rawChannelsCache!!
        }
        fetchChannelsFromApi()
        return rawChannelsCache!!
    }

    private suspend fun fetchBootConfig(): BootConfig {
        val response: String = httpClient.get(BOOT_URL) {
            parameter("appName", "web")
            parameter("appVersion", "1.0.0")
            parameter("deviceId", UUID.randomUUID().toString())
            parameter("deviceModel", "EntenCenterPlus")
            parameter("deviceVersion", "1.0")
            parameter("deviceType", "web")
            parameter("userId", "")
            parameter("deviceMake", "EntenCenter")
        }.bodyAsText()

        return json.decodeFromString(BootConfig.serializer(), response)
    }

    private fun parseChannelElement(element: JsonElement): Channel? {
        val obj = element.jsonObject
        val id = obj["_id"]?.jsonPrimitive?.content
            ?: obj["id"]?.jsonPrimitive?.content
            ?: return null
        val name = obj["name"]?.jsonPrimitive?.content
            ?: obj["callSign"]?.jsonPrimitive?.content
            ?: return null

        val description = obj["description"]?.jsonPrimitive?.content
        val category = obj["category"]?.jsonPrimitive?.content
            ?: obj["genre"]?.jsonPrimitive?.content

        val logoUrl = obj["images"]?.jsonArray?.mapNotNull { img ->
            val imgObj = img.jsonObject
            val type = imgObj["type"]?.jsonPrimitive?.content
            val url = imgObj["url"]?.jsonPrimitive?.content
            if ((type == "logo" || type == "poster" || type == "wide") && url != null) url else null
        }.firstOrNull()

        val channelNumber = obj["channelNumber"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
        val sortPosition = obj["position"]?.jsonPrimitive?.content?.toIntOrNull() ?: channelNumber

        val streamReference = obj["stitcher"]?.jsonObject?.let { stitcher ->
            stitcher["url"]?.jsonPrimitive?.content
        } ?: obj["stream"]?.jsonPrimitive?.content
            ?: obj["url"]?.jsonPrimitive?.content

        return Channel(
            id = id,
            providerId = this.providerId,
            name = name,
            logoUrl = logoUrl,
            group = category,
            sortPosition = sortPosition,
            isHidden = false,
            epgId = id,
            streamReference = streamReference
        )
    }

    private fun parseProgramsFromElement(element: JsonElement, channelId: String): List<Program> {
        val obj = element.jsonObject
        val schedule = obj["schedule"]?.jsonArray ?: JsonArray(emptyList())

        return schedule.mapNotNull { slot ->
            try {
                val slotObj = slot.jsonObject
                val programObj = slotObj["program"]?.jsonObject ?: slotObj
                val programId = programObj["_id"]?.jsonPrimitive?.content
                    ?: programObj["id"]?.jsonPrimitive?.content
                    ?: UUID.randomUUID().toString()
                val title = programObj["title"]?.jsonPrimitive?.content
                    ?: "Unbekannt"
                val description = programObj["description"]?.jsonPrimitive?.content
                val category = programObj["category"]?.jsonPrimitive?.content
                    ?: programObj["genre"]?.jsonPrimitive?.content

                val startMs = parsePlutoTime(programObj["startTime"])
                    ?: slotObj["startTime"]?.jsonPrimitive?.content?.toLongOrNull()
                    ?: 0L
                val endMs = parsePlutoTime(programObj["endTime"])
                    ?: slotObj["endTime"]?.jsonPrimitive?.content?.toLongOrNull()
                    ?: startMs + 3_600_000

                Program(
                    id = programId,
                    channelId = channelId,
                    title = title,
                    description = description,
                    category = category,
                    startTime = startMs,
                    endTime = endMs
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun parsePlutoTime(value: JsonElement?): Long? {
        if (value == null) return null
        return when {
            value.isPrimitive -> value.jsonPrimitive.content.toLongOrNull()
            value.isObject -> value.jsonObject["seconds"]?.jsonPrimitive?.content?.toLongOrNull()?.times(1000)
                ?: value.jsonObject["millis"]?.jsonPrimitive?.content?.toLongOrNull()
            else -> null
        }
    }
}
