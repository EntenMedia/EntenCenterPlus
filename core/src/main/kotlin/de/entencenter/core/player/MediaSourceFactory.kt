package de.entencenter.core.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaSource
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSourceFactory
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultHttpDataSourceFactory
import androidx.media3.dash.DashMediaSource
import androidx.media3.dash.DefaultDashChunkSource
import androidx.media3.drm.DefaultDrmSessionManager
import androidx.media3.drm.DrmSessionManager
import androidx.media3.drm.DrmSessionManagerProvider
import androidx.media3.drm.FrameworkMediaDrm
import androidx.media3.drm.WidevineUtil
import androidx.media3.hls.HlsMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ProgressiveMediaSource
import de.entencenter.core.data.model.DrmConfig
import de.entencenter.core.data.model.M3uEntry
import de.entencenter.core.data.model.PlaybackItem
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

enum class MediaType {
    HLS, DASH, FILE, PROGRESSIVE
}

@OptIn(UnstableApi::class)
class MediaSourceFactory private constructor(
    private val context: Context,
    private val defaultDrmSessionManager: DrmSessionManager?,
    private val userAgent: String
) {

    private companion object {
        private const val TAG = "MediaSourceFactory"
        private const val DEFAULT_USER_AGENT = "EntenCenterPlus/1.0"
        @Volatile
        private var INSTANCE: MediaSourceFactory? = null

        val clearKeyUuid: UUID = UUID.fromString("1077efec-c0b2-4d02-bace-03d31a3e7e3f")

        fun getInstance(context: Context): MediaSourceFactory {
            return INSTANCE ?: synchronized(this) {
                MediaSourceFactory(
                    context.applicationContext,
                    null,
                    DEFAULT_USER_AGENT
                ).also { INSTANCE = it }
            }
        }

        fun getInstanceWithDrm(
            context: Context,
            defaultDrmSessionManager: DrmSessionManager
        ): MediaSourceFactory {
            return INSTANCE ?: synchronized(this) {
                MediaSourceFactory(
                    context.applicationContext,
                    defaultDrmSessionManager,
                    DEFAULT_USER_AGENT
                ).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                INSTANCE = null
            }
        }
    }

    private val executor: ExecutorService = Executors.newFixedThreadPool(2)

    private val baseDataSourceFactory: DataSource.Factory
        get() = DefaultDataSourceFactory(
            context,
            null,
            DefaultHttpDataSourceFactory(userAgent, null)
        )

    /**
     * Erstellt eine [MediaSource] für ein [PlaybackItem].
     * Beachtet MIME-Type, Dateiendung, DRM-Konfiguration und benutzerdefinierte HTTP-Header.
     */
    fun createMediaSource(item: PlaybackItem): MediaSource {
        val headers = item.httpHeaders ?: emptyMap()
        val dataSourceFactory = createDataSourceFactory(headers)
        val uri = item.uri
        val mimeType = item.mimeType
        val type = detectMediaType(uri, mimeType)

        val drmProvider = if (item.drmConfig != null) {
            createDrmSessionManagerProvider(item.drmConfig)
        } else {
            null
        }

        return when (type) {
            MediaType.HLS -> createHlsSource(dataSourceFactory, uri, drmProvider)
            MediaType.DASH -> createDashSource(dataSourceFactory, uri, drmProvider)
            MediaType.FILE -> createFileSource(dataSourceFactory, uri)
            MediaType.PROGRESSIVE -> createProgressiveSource(dataSourceFactory, uri, drmProvider)
        }
    }

    /**
     * Erstellt eine [MediaSource] für einen [M3uEntry].
     * Wertet #EXTVLCOPT-Attribute wie User-Agent, Referer und optionale DRM-Hinweise aus.
     */
    fun createMediaSource(entry: M3uEntry): MediaSource {
        val headers = entry.attributes.filterKeys {
            it.equals("User-Agent", ignoreCase = true) || it.equals("Referer", ignoreCase = true)
        }
        val dataSourceFactory = createDataSourceFactory(headers)
        val uri = Uri.parse(entry.url)
        val type = detectMediaType(uri, null)

        val drmProvider = if (entry.attributes.containsKey("drm_license_url")) {
            val drmConfig = DrmConfig(
                drmScheme = entry.attributes["drm_scheme"] ?: "widevine",
                licenseServerUrl = entry.attributes["drm_license_url"] ?: "",
                licenseRequestHeaders = entry.attributes.filterKeys { it.startsWith("drm_header_") }
            )
            createDrmSessionManagerProvider(drmConfig)
        } else {
            null
        }

        return when (type) {
            MediaType.HLS -> createHlsSource(dataSourceFactory, uri, drmProvider)
            MediaType.DASH -> createDashSource(dataSourceFactory, uri, drmProvider)
            else -> createProgressiveSource(dataSourceFactory, uri, drmProvider)
        }
    }

    /**
     * Erstellt eine [MediaSource] für eine explizite [Uri] ohne weitere Metadaten.
     */
    fun createMediaSource(uri: Uri, mimeType: String? = null): MediaSource {
        val type = detectMediaType(uri, mimeType)
        return when (type) {
            MediaType.HLS -> createHlsSource(baseDataSourceFactory, uri, null)
            MediaType.DASH -> createDashSource(baseDataSourceFactory, uri, null)
            MediaType.FILE -> createFileSource(baseDataSourceFactory, uri)
            MediaType.PROGRESSIVE -> createProgressiveSource(baseDataSourceFactory, uri, null)
        }
    }

    private fun createDataSourceFactory(extraHeaders: Map<String, String>): DataSource.Factory {
        if (extraHeaders.isEmpty()) {
            return baseDataSourceFactory
        }
        return object : DataSource.Factory {
            override fun createDataSource(): DataSource {
                val source = DefaultHttpDataSource(
                    userAgent,
                    null,
                    DefaultHttpDataSource.DEFAULT_CONNECT_TIMEOUT_MILLIS,
                    DefaultHttpDataSource.DEFAULT_READ_TIMEOUT_MILLIS,
                    true
                )
                extraHeaders.forEach { (key, value) ->
                    source.setRequestProperty(key, value)
                }
                return source
            }
        }
    }

    private fun createHlsSource(
        dataSourceFactory: DataSource.Factory,
        uri: Uri,
        drmProvider: DrmSessionManagerProvider?
    ): MediaSource {
        Log.d(TAG, "HLS-MediaSource erstellen: $uri")
        val factory = HlsMediaSource.Factory(dataSourceFactory)
        drmProvider?.let { factory.setDrmSessionManagerProvider(it) }
        return factory.createMediaSource(MediaItem.fromUri(uri))
    }

    private fun createDashSource(
        dataSourceFactory: DataSource.Factory,
        uri: Uri,
        drmProvider: DrmSessionManagerProvider?
    ): MediaSource {
        Log.d(TAG, "DASH-MediaSource erstellen: $uri")
        val factory = DashMediaSource.Factory(
            dataSourceFactory,
            DefaultDashChunkSource.Factory(dataSourceFactory)
        )
        drmProvider?.let { factory.setDrmSessionManagerProvider(it) }
        return factory.createMediaSource(MediaItem.fromUri(uri))
    }

    private fun createProgressiveSource(
        dataSourceFactory: DataSource.Factory,
        uri: Uri,
        drmProvider: DrmSessionManagerProvider?
    ): MediaSource {
        Log.d(TAG, "Progressive-MediaSource erstellen: $uri")
        val factory = ProgressiveMediaSource.Factory(
            dataSourceFactory,
            DefaultExtractorsFactory()
        )
        drmProvider?.let { factory.setDrmSessionManagerProvider(it) }
        return factory.createMediaSource(MediaItem.fromUri(uri))
    }

    private fun createFileSource(
        dataSourceFactory: DataSource.Factory,
        uri: Uri
    ): MediaSource {
        Log.d(TAG, "Datei-MediaSource erstellen: $uri")
        return ProgressiveMediaSource.Factory(
            dataSourceFactory,
            DefaultExtractorsFactory()
        ).createMediaSource(MediaItem.fromUri(uri))
    }

    private fun detectMediaType(uri: Uri, mimeType: String?): MediaType {
        mimeType?.let { mt ->
            return when {
                mt.startsWith("application/vnd.apple.mpegurl", ignoreCase = true) ||
                mt.startsWith("application/x-mpegurl", ignoreCase = true) ||
                mt.startsWith("audio/mpegurl", ignoreCase = true) -> MediaType.HLS
                mt.startsWith("application/dash+xml", ignoreCase = true) -> MediaType.DASH
            }
        }
        val path = uri.lastPathSegment ?: ""
        return when {
            path.endsWith(".m3u8", ignoreCase = true) -> MediaType.HLS
            path.endsWith(".mpd", ignoreCase = true) -> MediaType.DASH
            else -> MediaType.PROGRESSIVE
        }
    }

    private fun createDrmSessionManagerProvider(drmConfig: DrmConfig): DrmSessionManagerProvider {
        return object : DrmSessionManagerProvider {
            override fun getDrmSessionManager(uuid: UUID?, mimeType: String?): DrmSessionManager {
                val drmUuid = when (drmConfig.drmScheme.lowercase()) {
                    "widevine" -> WidevineUtil.WIDEVINE_UUID
                    "clearkey" -> clearKeyUuid
                    else -> throw IllegalArgumentException("Unsupported DRM scheme: ${drmConfig.drmScheme}")
                }
                return DefaultDrmSessionManager.Builder()
                    .setUuid(drmUuid)
                    .setExoMediaDrm(FrameworkMediaDrm(drmUuid))
                    .setLicenseServerUri(Uri.parse(drmConfig.licenseServerUrl))
                    .setRequestHeaders(drmConfig.licenseRequestHeaders)
                    .build()
            }

            override fun releaseDrmSessionManager(manager: DrmSessionManager) {
                manager.release()
            }
        }
    }
}
