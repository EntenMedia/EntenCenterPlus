package de.entencenter.core.service

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import io.ktor.client.HttpClient
import io.ktor.client.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.method
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import java.util.concurrent.TimeUnit

@Serializable
data class SmartHomeDevice(
    val id: String,
    val name: String,
    val type: SmartHomeDeviceType,
    val endpoint: String,
    val method: SmartHomeHttpMethod = SmartHomeHttpMethod.POST,
    val authType: SmartHomeAuthType = SmartHomeAuthType.NONE,
    val username: String? = null,
    val password: String? = null,
    val token: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val payloadOnSleepStart: String? = null,
    val payloadOnSleepEnd: String? = null,
    val payloadOnCancel: String? = null,
    val enabled: Boolean = true
)

enum class SmartHomeDeviceType { LIGHT, SWITCH, SCENE, GROUP, CUSTOM }
enum class SmartHomeHttpMethod { GET, POST, PUT }
enum class SmartHomeAuthType { NONE, BASIC, BEARER, API_KEY }

@Serializable
data class SmartHomeConfig(
    val enabled: Boolean = false,
    val devices: List<SmartHomeDevice> = emptyList(),
    val dimOnStart: Boolean = true,
    val turnOffOnEnd: Boolean = true,
    val restoreOnCancel: Boolean = true
)

interface SmartHomeController {
    suspend fun notifySleepStarted(remainingSeconds: Long)
    suspend fun notifySleepExpired()
    suspend fun notifySleepCancelled()
    fun isAvailable(): Boolean
}

class SmartHomeSleepTimerIntegration private constructor(
    private val context: Context,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO
) : SmartHomeController {

    private val client = HttpClient(OkHttp) {
        connectTimeout = 5000
        socketTimeout = 5000
    }

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "entencenter_smart_home_prefs",
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val configLock = Any()
    private var config: SmartHomeConfig = SmartHomeConfig()

    companion object {
        @Volatile
        private var INSTANCE: SmartHomeSleepTimerIntegration? = null

        fun getInstance(context: Context): SmartHomeSleepTimerIntegration {
            return INSTANCE ?: synchronized(SmartHomeSleepTimerIntegration::class) {
                INSTANCE ?: SmartHomeSleepTimerIntegration(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            synchronized(SmartHomeSleepTimerIntegration::class) {
                INSTANCE = null
            }
        }
    }

    init {
        loadConfigSync()
    }

    private fun loadConfigSync() {
        val json = prefs.getString("smart_home_config", null)
        config = if (json.isNullOrBlank()) SmartHomeConfig() else Json.decodeFromString(json)
    }

    suspend fun saveConfig(newConfig: SmartHomeConfig) {
        withContext(dispatcher) {
            synchronized(configLock) {
                config = newConfig
                prefs.edit().putString("smart_home_config", Json.encodeToString(newConfig)).apply()
            }
        }
    }

    fun getConfig(): SmartHomeConfig {
        synchronized(configLock) {
            return config
        }
    }

    override suspend fun notifySleepStarted(remainingSeconds: Long) {
        val currentConfig = getConfig()
        if (!currentConfig.enabled) return
        coroutineScope {
            currentConfig.devices.filter { it.enabled }.forEach { device ->
                launch {
                    sendCommand(device, device.payloadOnSleepStart)
                }
            }
        }
    }

    override suspend fun notifySleepExpired() {
        val currentConfig = getConfig()
        if (!currentConfig.enabled) return
        coroutineScope {
            currentConfig.devices.filter { it.enabled }.forEach { device ->
                launch {
                    sendCommand(device, device.payloadOnSleepEnd)
                }
            }
        }
    }

    override suspend fun notifySleepCancelled() {
        val currentConfig = getConfig()
        if (!currentConfig.enabled) return
        coroutineScope {
            currentConfig.devices.filter { it.enabled }.forEach { device ->
                launch {
                    sendCommand(device, device.payloadOnCancel)
                }
            }
        }
    }

    override fun isAvailable(): Boolean {
        val currentConfig = getConfig()
        return currentConfig.enabled && currentConfig.devices.any { it.enabled }
    }

    private suspend fun sendCommand(device: SmartHomeDevice, payload: String?) {
        if (payload.isNullOrBlank()) return
        try {
            client.request {
                url = device.endpoint
                method = when (device.method) {
                    SmartHomeHttpMethod.GET -> HttpMethod.Get
                    SmartHomeHttpMethod.POST -> HttpMethod.Post
                    SmartHomeHttpMethod.PUT -> HttpMethod.Put
                }
                device.headers.forEach { (key, value) -> header(key, value) }
                when (device.authType) {
                    SmartHomeAuthType.BASIC -> {
                        val user = device.username ?: ""
                        val pass = device.password ?: ""
                        val credentials = "$user:$pass".toByteArray()
                        val encoded = java.util.Base64.getEncoder().encodeToString(credentials)
                        header("Authorization", "Basic $encoded")
                    }
                    SmartHomeAuthType.BEARER -> {
                        device.token?.let { header("Authorization", "Bearer $it") }
                    }
                    SmartHomeAuthType.API_KEY -> {
                        // API key is expected to be already present in custom headers
                    }
                    SmartHomeAuthType.NONE -> {}
                }
                contentType(ContentType.Application.Json)
                body = payload
            }
        } catch (e: Exception) {
            // Optional integration: failures must not disturb the sleep timer
        }
    }

    fun shutdown() {
        scope.cancel()
        try {
            client.close()
        } catch (e: Exception) {
            // ignore
        }
    }
}
