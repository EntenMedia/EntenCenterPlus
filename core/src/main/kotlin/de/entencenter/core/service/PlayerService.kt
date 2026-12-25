package de.entencenter.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.app.ServiceStartNotAllowedException
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlayerService : MediaSessionService() {

    companion object {
        const val ACTION_PLAY = "de.entencenter.core.service.action.PLAY"
        const val ACTION_PAUSE = "de.entencenter.core.service.action.PAUSE"
        const val ACTION_STOP = "de.entencenter.core.service.action.STOP"
        const val CHANNEL_ID = "de.entencenter.core.service.player"
        const val NOTIFICATION_ID = 1
    }

    private val player: ExoPlayer by lazy {
        ExoPlayer.Builder(this).build().also { exoPlayer ->
            exoPlayer.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                    // Die MediaSession spiegelt den Player-Zustand automatisch wider.
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    // Optional: Benachrichtigung oder UI aktualisieren.
                }
            })
        }
    }

    private val mediaSession: MediaSession by lazy {
        MediaSession.Builder(this, player).build()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundServiceCompat()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Entencenter Player",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Medienwiedergabe im Hintergrund"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    @OptIn(UnstableApi::class)
    private fun startForegroundServiceCompat() {
        val notification = buildNotification()
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
            )
        } catch (e: ServiceStartNotAllowedException) {
            // Der Service kann nicht im Vordergrund gestartet werden.
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildNotification(): Notification {
        val intent = Intent(this, PlayerService::class.java).apply {
            action = ACTION_PLAY
        }
        val pendingIntent = PendingIntent.getService(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Entencenter Player")
            .setContentText("Medienwiedergabe aktiv")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
    }

    override fun onGetSession(controllerSessionToken: MediaSession.ControllerToken): MediaSession {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            return START_NOT_STICKY
        }
        when (intent.action) {
            ACTION_PLAY -> play()
            ACTION_PAUSE -> pause()
            ACTION_STOP -> {
                stop()
                stopSelf(startId)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        player.release()
        super.onDestroy()
    }

    fun loadMediaItem(mediaItem: MediaItem) {
        scope.launch {
            val dataSourceFactory = DefaultDataSource.Factory(this@PlayerService)
            val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(mediaItem)
            player.setMediaSource(mediaSource)
            player.prepare()
        }
    }

    fun setMediaItem(mediaItem: MediaItem) {
        scope.launch {
            player.setMediaItem(mediaItem)
            player.prepare()
        }
    }

    fun play() {
        player.play()
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
    }

    fun stop() {
        player.stop()
    }

    fun release() {
        player.release()
    }

    val currentPosition: Long
        get() = player.currentPosition

    val duration: Long
        get() = player.duration

    val isPlaying: Boolean
        get() = player.isPlaying

    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }
}
