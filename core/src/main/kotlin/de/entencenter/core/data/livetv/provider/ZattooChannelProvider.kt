package de.entencenter.core.data.livetv.provider

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.model.StreamType
import de.entencenter.core.data.model.DrmConfig
import de.entencenter.core.security.CredentialStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.contentType
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.get
import io.ktor.client.request.setBody
import io.ktor.client.response.body
import io.ktor.client.response.isSuccess
import io.ktor.client.response.status
import io.ktor.client.statement.*
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

@Serializable
private data class ZattooSessionResponse(
    val token: String,
    val userId: String,
    val expiresAt: Long
)

@Serializable
private data class ZattooChannelResponse(
    val id: String,
    val name: String,
    val logo: String?,
    val number: Int?,
    val hd: Boolean?
)

@Serializable
private data class ZattooProgramResponse(
    val id: String,
    val title: String,
    val description: String?,
    val start: Long,
    val stop: Long,
    val genre: String?,
    val rating: String?
)

@Serializable
private data class ZattooStreamResponse(
    val url: String,
    val type: String?,
    val drm: Boolean?
)

@Serializable
private data class ZattooLoginRequest(
    val username: String,
    val password: String
)

class ZattooChannelProvider private constructor(
    private val context: Context,
    private val credentialStore: CredentialStore,
    private val httpClient: HttpClient
) : ChannelProvider {

    override val providerId: String = "zattoo"
    override val displayName: String = "Zattoo Free"
    override val requiresLogin: Boolean = true

    override val isLoggedIn: Boolean
        get() = sessionToken != null && System.currentTimeMillis() < loginExpiry

    private val baseUrl = "https://zattoo.com"
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private var sessionToken: String? = null
    private var userId: String? = null
    private var loginExpiry: Long = 0

    private val tvLimitPrefs: SharedPreferences by lazy {
        context.getSharedPreferences("zattoo_tv_limit", Context.MODE_PRIVATE)
    }

    init {
        sessionToken = credentialStore.getString("zattoo_session_token")
        userId = credentialStore.getString("zattoo_user_id")
        val storedExpiry = credentialStore.getLong("zattoo_login_expiry", 0)
        loginExpiry = if (storedExpiry > System.currentTimeMillis()) storedExpiry else 0
        if (sessionToken == null) {
            loginExpiry = 0
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: ZattooChannelProvider? = null

        fun get(
            context: Context,
            credentialStore: CredentialStore,
            httpClient: HttpClient
        ): ZattooChannelProvider {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ZattooChannelProvider(context, credentialStore, httpClient).also { INSTANCE = it }
            }
        }
    }

    override suspend fun login(username: String, password: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val response = httpClient.post("$baseUrl/api/v2/session") {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(ZattooLoginRequest(username, password)))
                }
                if (response.isSuccess) {
                    val data = response.body<ZattooSessionResponse>()
                    sessionToken = data.token
                    userId = data.userId
                    loginExpiry = data.expiresAt.coerceAtLeast(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
                    credentialStore.putString("zattoo_session_token", sessionToken!!)
                    credentialStore.putString("zattoo_user_id", userId!!)
                    credentialStore.putLong("zattoo_login_expiry", loginExpiry)
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        }
    }

    override suspend fun logout(): Unit {
        withContext(Dispatchers.IO) {
            sessionToken = null
            userId = null
            loginExpiry = 0
            credentialStore.delete("zattoo_session_token")
            credentialStore.delete("zattoo_user_id")
            credentialStore.delete("zattoo_login_expiry")
        }
    }

    override suspend fun getChannels(): List<Channel> {
        return withContext(Dispatchers.IO) {
            ensureLoggedIn()
            val response = httpClient.get("$baseUrl/api/v2/channels") {
                header("Authorization", "Bearer $sessionToken")
            }
            if (!response.isSuccess) {
                emptyList()
            } else {
                val data = response.body<List<ZattooChannelResponse>>()
                data.map { channel ->
                    Channel(
                        id = channel.id,
                        providerId = providerId,
                        name = channel.name,
                        logoUrl = channel.logo,
                        channelNumber = channel.number ?: 0,
                        isHd = channel.hd ?: false,
                        streamType = StreamType.HLS,
                        isAvailable = true
                    )
                }
            }
        }
    }

    override suspend fun getChannel(channelId: String): Channel? {
        return withContext(Dispatchers.IO) {
            getChannels().firstOrNull { it.id == channelId }
        }
    }

    override suspend fun getPrograms(channelId: String, from: Long, to: Long): List<Program> {
        return withContext(Dispatchers.IO) {
            ensureLoggedIn()
            val response = httpClient.get("$baseUrl/api/v2/epg/$channelId") {
                header("Authorization", "Bearer $sessionToken")
                parameter("from", from.toString())
                parameter("to", to.toString())
            }
            if (!response.isSuccess) {
                emptyList()
            } else {
                val data = response.body<List<ZattooProgramResponse>>()
                data.map { program ->
                    Program(
                        id = program.id,
                        channelId = channelId,
                        title = program.title,
                        description = program.description ?: "",
                        startTime = program.start,
                        endTime = program.stop,
                        genre = program.genre,
                        fskRating = parseFsk(program.rating)
                    )
                }
            }
        }
    }

    override suspend fun getProgram(channelId: String, time: Long): Program? {
        return withContext(Dispatchers.IO) {
            val programs = getPrograms(channelId, time - TimeUnit.HOURS.toMillis(3), time + TimeUnit.HOURS.toMillis(3))
            programs.firstOrNull { it.startTime <= time && it.endTime > time }
        }
    }

    override suspend fun getStreamInfo(channelId: String): StreamInfo {
        return withContext(Dispatchers.IO) {
            ensureLoggedIn()
            val response = httpClient.get("$baseUrl/api/v2/stream/$channelId") {
                header("Authorization", "Bearer $sessionToken")
            }
            if (!response.isSuccess) {
                StreamInfo(
                    url = "",
                    streamType = StreamType.HLS,
                    drmConfig = null,
                    contentType = "application/vnd.apple.mpegurl",
                    isValid = false
                )
            } else {
                val data = response.body<ZattooStreamResponse>()
                StreamInfo(
                    url = data.url,
                    streamType = when (data.type) {
                        "dash" -> StreamType.DASH
                        "smooth" -> StreamType.SMOOTH
                        else -> StreamType.HLS
                    },
                    drmConfig = if (data.drm == true) {
                        DrmConfig(
                            keySystem = "com.widevine.alpha",
                            licenseServer = "$baseUrl/api/v2/drm/license",
                            customHeaders = mapOf("Authorization" to "Bearer $sessionToken")
                        )
                    } else null,
                    contentType = "application/vnd.apple.mpegurl",
                    isValid = true
                )
            }
        }
    }

    override suspend fun refreshToken(): Boolean {
        return withContext(Dispatchers.IO) {
            if (sessionToken == null) {
                false
            } else {
                try {
                    val response = httpClient.post("$baseUrl/api/v2/session/refresh") {
                        header("Authorization", "Bearer $sessionToken")
                    }
                    if (response.isSuccess) {
                        val data = response.body<ZattooSessionResponse>()
                        sessionToken = data.token
                        loginExpiry = data.expiresAt
                        credentialStore.putString("zattoo_session_token", sessionToken!!)
                        credentialStore.putLong("zattoo_login_expiry", loginExpiry)
                        true
                    } else {
                        false
                    }
                } catch (e: Exception) {
                    false
                }
            }
        }
    }

    private suspend fun ensureLoggedIn() {
        if (!isLoggedIn) {
            throw IllegalStateException("Zattoo login required")
        }
    }

    private fun parseFsk(rating: String?): Int? {
        return when (rating) {
            "0" -> 0
            "6" -> 6
            "12" -> 12
            "16" -> 16
            "18" -> 18
            else -> null
        }
    }
}
