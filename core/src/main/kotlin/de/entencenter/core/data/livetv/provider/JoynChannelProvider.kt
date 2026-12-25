package de.entencenter.core.data.livetv.provider

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.model.StreamType
import de.entencenter.core.model.DrmConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.contentType
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.isSuccess
import io.ktor.http.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.content
import kotlinx.serialization.json.emptyJsonArray
import kotlinx.serialization.json.encodeToString
import kotlinx.serialization.json.parseToJsonElement

interface CredentialStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class EncryptedSharedPreferencesCredentialStore private constructor(
    private val preferences: EncryptedSharedPreferences
) : CredentialStore {
    override fun getString(key: String): String? = preferences.getString(key, null)

    override fun putString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }

    companion object {
        @JvmStatic
        fun create(context: Context): EncryptedSharedPreferencesCredentialStore {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256-GCM)
                .build()
            val preferences = EncryptedSharedPreferences.create(
                context,
                "entencenter_joyn_credentials",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256-SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256-GCM
            )
            return EncryptedSharedPreferencesCredentialStore(preferences)
        }
    }
}

@Serializable
data class GraphQLRequest(
    val query: String,
    val variables: Map<String, Any>? = null
)

class JoynException(message: String) : Exception(message)

class JoynChannelProvider private constructor(
    private val httpClient: HttpClient,
    private val credentialStore: CredentialStore
) : ChannelProvider {

    override val providerId: String = "joyn"
    override val displayName: String = "Joyn"
    override val requiresLogin: Boolean = true

    private const val GRAPHQL_ENDPOINT = "https://api.joyn.de/graphql"
    private const val TOKEN_ENDPOINT = "https://auth.joyn.de/oauth/token"

    private const val CREDENTIAL_USERNAME = "joyn_username"
    private const val CREDENTIAL_PASSWORD = "joyn_password"
    private const val CREDENTIAL_ACCESS_TOKEN = "joyn_access_token"
    private const val CREDENTIAL_REFRESH_TOKEN = "joyn_refresh_token"
    private const val CREDENTIAL_TOKEN_EXPIRY = "joyn_token_expiry"

    private val serializersJson = Json {
        ignoreUnknownKeys = true
        allowStructuredMapKeys = true
    }

    override fun loadChannels(): Flow<List<Channel>> = flow {
        val accessToken = ensureValidToken()
        val query = """
            query {
                liveChannels {
                    id
                    name
                    logo
                    group
                    position
                    epgId
                    streamId
                    isHidden
                }
            }
        """.trimIndent()

        val response = httpClient.post(GRAPHQL_ENDPOINT) {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $accessToken")
            body = serializersJson.encodeToString(GraphQLRequest(query))
        }

        if (!response.isSuccess) {
            throw JoynException("Joyn-Kanalliste konnte nicht geladen werden (HTTP ${response.status})")
        }

        val jsonElement = serializersJson.parseToJsonElement(response.bodyAsText())
        val data = jsonElement.jsonObject["data"]?.jsonObject
            ?: throw JoynException("Keine Daten in der Joyn-Kanalliste-Antwort")
        val channelsArray = data["liveChannels"]?.jsonArray ?: emptyJsonArray()

        val channels = channelsArray.mapNotNull { element ->
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.content ?: "Joyn Sender"
            val logo = obj["logo"]?.jsonPrimitive?.content
            val group = obj["group"]?.jsonPrimitive?.content
            val position = obj["position"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
            val epgId = obj["epgId"]?.jsonPrimitive?.content
            val streamId = obj["streamId"]?.jsonPrimitive?.content
            val isHidden = obj["isHidden"]?.jsonPrimitive?.content?.toBooleanOrNull() ?: false

            Channel(
                id = id,
                providerId = providerId,
                name = name,
                logoUrl = logo,
                group = group,
                sortPosition = position,
                isHidden = isHidden,
                epgId = epgId,
                streamRef = streamId
            )
        }

        emit(channels)
    }

    override suspend fun loadProgram(epgId: String, from: Long, to: Long): List<Program> {
        val accessToken = ensureValidToken()
        val query = """
            query Epgs($epgId: String!, $from: Long!, $to: Long!) {
                epg(epgId: $epgId, from: $from, to: $to) {
                    id
                    title
                    description
                    startTime
                    endTime
                    category
                }
            }
        """.trimIndent()

        val variables = mapOf(
            "epgId" to epgId,
            "from" to from,
            "to" to to
        )

        val response = httpClient.post(GRAPHQL_ENDPOINT) {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $accessToken")
            body = serializersJson.encodeToString(GraphQLRequest(query, variables))
        }

        if (!response.isSuccess) {
            throw JoynException("Joyn-EPG konnte nicht geladen werden (HTTP ${response.status})")
        }

        val jsonElement = serializersJson.parseToJsonElement(response.bodyAsText())
        val data = jsonElement.jsonObject["data"]?.jsonObject ?: return emptyList()
        val epgArray = data["epg"]?.jsonArray ?: emptyJsonArray()

        val now = System.currentTimeMillis()

        return epgArray.mapNotNull { element ->
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.content ?: "Ohne Titel"
            val description = obj["description"]?.jsonPrimitive?.content
            val startTime = obj["startTime"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0
            val endTime = obj["endTime"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0
            val category = obj["category"]?.jsonPrimitive?.content

            val progress = calculateProgress(startTime, endTime, now)

            Program(
                id = id,
                epgId = epgId,
                title = title,
                description = description,
                startTime = startTime,
                endTime = endTime,
                category = category,
                progress = progress
            )
        }
    }

    override suspend fun resolveStream(channelId: String): StreamInfo {
        val accessToken = ensureValidToken()
        val query = """
            query Stream($channelId: String!) {
                stream(channelId: $channelId) {
                    url
                    type
                    drmLicenseUrl
                    drmKeyRequestProperties
                    userAgent
                    referer
                }
            }
        """.trimIndent()

        val variables = mapOf("channelId" to channelId)

        val response = httpClient.post(GRAPHQL_ENDPOINT) {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $accessToken")
            body = serializersJson.encodeToString(GraphQLRequest(query, variables))
        }

        if (!response.isSuccess) {
            throw JoynException("Joyn-Stream konnte nicht aufgelöst werden (HTTP ${response.status})")
        }

        val jsonElement = serializersJson.parseToJsonElement(response.bodyAsText())
        val data = jsonElement.jsonObject["data"]?.jsonObject
            ?: throw JoynException("Keine Stream-Daten in der Joyn-Antwort")
        val streamObj = data["stream"]?.jsonObject
            ?: throw JoynException("Kein Stream-Objekt in der Joyn-Antwort")

        val url = streamObj["url"]?.jsonPrimitive?.content
            ?: throw JoynException("Keine Stream-URL von Joyn erhalten")
        val typeString = streamObj["type"]?.jsonPrimitive?.content ?: "HLS"
        val type = when (typeString.lowercase()) {
            "dash" -> StreamType.DASH
            "file" -> StreamType.FILE
            else -> StreamType.HLS
        }

        val headers = mutableMapOf<String, String>()
        streamObj["userAgent"]?.jsonPrimitive?.content?.let { headers["User-Agent"] = it }
        streamObj["referer"]?.jsonPrimitive?.content?.let { headers["Referer"] = it }

        val drmLicenseUrl = streamObj["drmLicenseUrl"]?.jsonPrimitive?.content
        val drmConfig = if (drmLicenseUrl.isNullOrBlank()) {
            null
        } else {
            val properties = mutableMapOf<String, String>()
            streamObj["drmKeyRequestProperties"]?.jsonObject?.entries?.forEach { (key, value) ->
                properties[key] = value.jsonPrimitive?.content ?: ""
            }
            DrmConfig(
                scheme = "com.widevine.alpha",
                licenseUrl = drmLicenseUrl,
                keyRequestProperties = properties
            )
        }

        return StreamInfo(
            url = url,
            type = type,
            httpHeaders = headers,
            drmConfig = drmConfig,
            isRecordable = false
        )
    }

    override fun isRecordable(channelId: String): Boolean = false

    suspend fun login(username: String, password: String): String {
        return loginWithCredentials(username, password)
    }

    suspend fun logout() {
        credentialStore.remove(CREDENTIAL_USERNAME)
        credentialStore.remove(CREDENTIAL_PASSWORD)
        credentialStore.remove(CREDENTIAL_ACCESS_TOKEN)
        credentialStore.remove(CREDENTIAL_REFRESH_TOKEN)
        credentialStore.remove(CREDENTIAL_TOKEN_EXPIRY)
    }

    private suspend fun ensureValidToken(): String {
        val storedToken = credentialStore.getString(CREDENTIAL_ACCESS_TOKEN)
        val expiry = credentialStore.getString(CREDENTIAL_TOKEN_EXPIRY)?.toLongOrNull() ?: 0

        if (storedToken != null && System.currentTimeMillis() < expiry - 60_000) {
            return storedToken
        }

        val refreshToken = credentialStore.getString(CREDENTIAL_REFRESH_TOKEN)
        if (refreshToken != null && refreshToken.isNotEmpty()) {
            return refreshAccessToken(refreshToken)
        }

        val username = credentialStore.getString(CREDENTIAL_USERNAME)
        val password = credentialStore.getString(CREDENTIAL_PASSWORD)
        if (username != null && password != null && username.isNotEmpty() && password.isNotEmpty()) {
            return loginWithCredentials(username, password)
        }

        return loginAnonymously()
    }

    private suspend fun loginWithCredentials(username: String, password: String): String {
        val response = httpClient.post(TOKEN_ENDPOINT) {
            contentType(ContentType.Application.Json)
            body = serializersJson.encodeToString(
                mapOf(
                    "grant_type" to "password",
                    "username" to username,
                    "password" to password,
                    "client_id" to "entencenter_plus"
                )
            )
        }

        if (!response.isSuccess) {
            throw JoynException("Joyn-Login fehlgeschlagen (HTTP ${response.status})")
        }

        val jsonElement = serializersJson.parseToJsonElement(response.bodyAsText())
        val accessToken = jsonElement["access_token"]?.jsonPrimitive?.content
            ?: throw JoynException("Joyn-Login fehlgeschlagen: Kein Access-Token erhalten")
        val refreshToken = jsonElement["refresh_token"]?.jsonPrimitive?.content ?: ""
        val expiresIn = jsonElement["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600L

        val expiry = System.currentTimeMillis() + (expiresIn * 1000)
        credentialStore.putString(CREDENTIAL_USERNAME, username)
        credentialStore.putString(CREDENTIAL_PASSWORD, password)
        credentialStore.putString(CREDENTIAL_ACCESS_TOKEN, accessToken)
        credentialStore.putString(CREDENTIAL_REFRESH_TOKEN, refreshToken)
        credentialStore.putString(CREDENTIAL_TOKEN_EXPIRY, expiry.toString())

        return accessToken
    }

    private suspend fun refreshAccessToken(refreshToken: String): String {
        val response = httpClient.post(TOKEN_ENDPOINT) {
            contentType(ContentType.Application.Json)
            body = serializersJson.encodeToString(
                mapOf(
                    "grant_type" to "refresh_token",
                    "refresh_token" to refreshToken,
                    "client_id" to "entencenter_plus"
                )
            )
        }

        if (!response.isSuccess) {
            val username = credentialStore.getString(CREDENTIAL_USERNAME)
            val password = credentialStore.getString(CREDENTIAL_PASSWORD)
            if (username != null && password != null && username.isNotEmpty() && password.isNotEmpty()) {
                return loginWithCredentials(username, password)
            }
            throw JoynException("Joyn-Token-Refresh fehlgeschlagen (HTTP ${response.status})")
        }

        val jsonElement = serializersJson.parseToJsonElement(response.bodyAsText())
        val accessToken = jsonElement["access_token"]?.jsonPrimitive?.content
            ?: throw JoynException("Joyn-Token-Refresh fehlgeschlagen: Kein Access-Token erhalten")
        val newRefreshToken = jsonElement["refresh_token"]?.jsonPrimitive?.content ?: refreshToken
        val expiresIn = jsonElement["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600L

        val expiry = System.currentTimeMillis() + (expiresIn * 1000)
        credentialStore.putString(CREDENTIAL_ACCESS_TOKEN, accessToken)
        credentialStore.putString(CREDENTIAL_REFRESH_TOKEN, newRefreshToken)
        credentialStore.putString(CREDENTIAL_TOKEN_EXPIRY, expiry.toString())

        return accessToken
    }

    private suspend fun loginAnonymously(): String {
        throw JoynException("Joyn-Anmeldung erforderlich. Bitte Benutzername und Passwort eingeben.")
    }

    private fun calculateProgress(startTime: Long, endTime: Long, now: Long): Float {
        return if (now < startTime) {
            0f
        } else if (now > endTime) {
            1f
        } else {
            val duration = endTime - startTime
            if (duration <= 0) 0f else ((now - startTime).toFloat() / duration).coerceIn(0f, 1f)
        }
    }
}
