package de.entencenter.core.data.drm

import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.drm.DefaultDrmSessionManager
import androidx.media3.drm.DrmSessionEventListener
import androidx.media3.drm.DrmSessionManager as Media3DrmSessionManager
import androidx.media3.drm.FrameworkMediaDrm
import androidx.media3.drm.HttpMediaDrmCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DrmSessionManager private constructor(
    private val context: Context,
    private val licenseClient: DrmLicenseClient,
    private val coroutineScope: CoroutineScope
) {

    private val sessions = ConcurrentHashMap<String, SessionEntry>()

    companion object {
        private const val TAG = "DrmSessionManager"
        private const val RENEWAL_LEAD_TIME_MS: Long = 5L * 60L * 1000L

        @Volatile
        private var INSTANCE: DrmSessionManager? = null

        fun getInstance(
            context: Context,
            licenseClient: DrmLicenseClient,
            coroutineScope: CoroutineScope
        ): DrmSessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DrmSessionManager(context.applicationContext, licenseClient, coroutineScope).also {
                    INSTANCE = it
                }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    fun getOrCreate(contentId: String, drmConfig: DrmConfig): Media3DrmSessionManager {
        val existing = sessions[contentId]
        if (existing != null && !existing.released) {
            existing.retainCount.incrementAndGet()
            return existing.manager
        }

        val manager = buildMedia3DrmSessionManager(drmConfig)
        val entry = SessionEntry(manager, drmConfig)
        sessions[contentId] = entry

        if (drmConfig.isRenewable && drmConfig.tokenExpiryMs != null) {
            scheduleRenewalLocked(contentId, drmConfig.tokenExpiryMs)
        }

        return manager
    }

    fun release(contentId: String) {
        val entry = sessions[contentId] ?: return
        val newCount = entry.retainCount.decrementAndGet()
        if (newCount <= 0) {
            sessions.remove(contentId)
            entry.release()
        }
    }

    fun releaseAll() {
        sessions.values.forEach { it.release() }
        sessions.clear()
    }

    fun renewLicense(contentId: String) {
        val entry = sessions[contentId] ?: return
        coroutineScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val newToken = licenseClient.refreshToken(entry.drmConfig)
                    val updatedConfig = entry.drmConfig.copy(
                        token = newToken,
                        tokenExpiryMs = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)
                    )
                    val newManager = buildMedia3DrmSessionManager(updatedConfig)
                    val newEntry = SessionEntry(newManager, updatedConfig)
                    val replaced = sessions.replace(contentId, entry, newEntry)
                    if (replaced) {
                        entry.release()
                    }
                    scheduleRenewalLocked(contentId, updatedConfig.tokenExpiryMs!!)
                }
            } catch (e: Exception) {
                Log.w(TAG, "DRM-Lizenz-Erneuerung fehlgeschlagen für $contentId", e)
            }
        }
    }

    private fun buildMedia3DrmSessionManager(drmConfig: DrmConfig): DefaultDrmSessionManager {
        val uuid = drmSchemeToUuid(drmConfig.drmScheme)
        val callback = HttpMediaDrmCallback(
            drmConfig.licenseUrl,
            DefaultHttpDataSource.Factory()
        )
        drmConfig.headers.forEach { (key, value) ->
            callback.setKeyRequestProperty(key, value)
        }
        drmConfig.token?.let { token ->
            callback.setKeyRequestProperty("Authorization", "Bearer $token")
        }

        return DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(uuid, FrameworkMediaDrm.DEFAULT_PROVIDER)
            .setListener(object : DrmSessionEventListener {
                override fun onDrmKeysLoaded(drmSessionManager: Media3DrmSessionManager, drmSessionId: Any?) {
                    Log.d(TAG, "DRM-Schlüssel geladen")
                }

                override fun onDrmKeysRemoved(drmSessionManager: Media3DrmSessionManager, drmSessionId: Any?) {
                    Log.d(TAG, "DRM-Schlüssel entfernt")
                }

                override fun onDrmSessionManagerError(
                    drmSessionManager: Media3DrmSessionManager,
                    drmSessionId: Any?,
                    error: Exception
                ) {
                    Log.e(TAG, "DRM-Sitzungsfehler", error)
                }
            })
            .build(callback)
    }

    private fun drmSchemeToUuid(scheme: String): UUID {
        return when (scheme.uppercase()) {
            "WIDEVINE" -> C.WIDEVINE_UUID
            "CLEARKEY" -> C.CLEARKEY_UUID
            else -> throw IllegalArgumentException("Nicht unterstütztes DRM-Schema: $scheme")
        }
    }

    private fun scheduleRenewalLocked(contentId: String, expiryMs: Long) {
        val entry = sessions[contentId] ?: return
        entry.renewalJob?.cancel()
        val delayMs = expiryMs - System.currentTimeMillis() - RENEWAL_LEAD_TIME_MS
        if (delayMs <= 0) {
            renewLicense(contentId)
            return
        }
        entry.renewalJob = coroutineScope.launch {
            try {
                delay(delayMs)
                renewLicense(contentId)
            } catch (e: Exception) {
                Log.w(TAG, "DRM-Erneuerungs-Verzögerung unterbrochen", e)
            }
        }
    }

    private class SessionEntry(
        val manager: DefaultDrmSessionManager,
        val drmConfig: DrmConfig
    ) {
        val retainCount = AtomicInteger(1)
        var released: Boolean = false
        var renewalJob: Job? = null

        fun release() {
            if (released) return
            released = true
            renewalJob?.cancel()
        }
    }
}
