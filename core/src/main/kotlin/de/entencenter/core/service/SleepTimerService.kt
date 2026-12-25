package de.entencenter.core.service

import android.app.PendingIntent
import android.app.Service
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SleepTimerService : Service() {

    private const val PREF_NAME = "de.entencenter.core.service.sleep_timer"
    private const val KEY_ACTIVE = "active"
    private const val KEY_END_TIME = "end_time"
    private const val KEY_DURATION_MS = "duration_ms"

    private const val CHANNEL_ID = "de.entencenter.core.service.sleep_timer_channel"
    private const val NOTIFICATION_ID = 10_001

    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var playerConnection: PlayerConnection

    private var timerJob: Job? = null
    private var isWakeLockHeld = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SleepTimerService:wake_lock")
        playerConnection = PlayerConnection.getInstance(this)
        createNotificationChannelIfNeeded()
        restoreTimerIfNeeded()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START_TIMER -> {
                val durationMs = intent?.getLongExtra(EXTRA_DURATION_MS, 0L) ?: 0L
                if (durationMs > 0) {
                    startTimer(durationMs)
                }
            }
            ACTION_STOP_TIMER -> stopTimer()
            ACTION_CHECK_TIMER -> restoreTimerIfNeeded()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        timerJob?.cancel()
        timerJob = null
        releaseWakeLockIfHeld()
        super.onDestroy()
    }

    fun bindPlayer(player: Player) {
        playerConnection.setPlayer(player)
    }

    fun unbindPlayer() {
        playerConnection.setPlayer(null)
    }

    private fun startTimer(durationMs: Long) {
        stopTimerInternal()
        val endTime = System.currentTimeMillis() + durationMs
        persistState(true, endTime, durationMs)
        wakeLock.acquire()
        isWakeLockHeld = true
        startForeground(NOTIFICATION_ID, buildNotification(durationMs))

        timerJob = scope.launch {
            delay(durationMs)
            withContext(Dispatchers.Main.immediate) {
                onTimerExpired()
            }
        }
    }

    private fun stopTimer() {
        stopTimerInternal()
        persistState(false, 0L, 0L)
        releaseWakeLockIfHeld()
        stopForeground(true)
    }

    private fun stopTimerInternal() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun restoreTimerIfNeeded() {
        if (!sharedPreferences.getBoolean(KEY_ACTIVE, false)) return
        val endTime = sharedPreferences.getLong(KEY_END_TIME, 0L)
        val remaining = endTime - System.currentTimeMillis()
        if (remaining > 0) {
            startTimer(remaining)
        } else {
            onTimerExpired()
        }
    }

    private fun onTimerExpired() {
        stopTimerInternal()
        persistState(false, 0L, 0L)
        releaseWakeLockIfHeld()
        stopForeground(true)
        playerConnection.controller?.pause()
        showExpiredNotification()
    }

    private fun releaseWakeLockIfHeld() {
        if (isWakeLockHeld) {
            wakeLock.release()
            isWakeLockHeld = false
        }
    }

    private fun buildNotification(remainingMs: Long): NotificationCompat.Builder {
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(remainingMs)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val stopIntent = Intent(this, SleepTimerService::class.java).apply {
            action = ACTION_STOP_TIMER
        }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_pause)
            .setContentTitle("Einschlaf-Timer aktiv")
            .setContentText("Wiedergabe stoppt in ${minutes} min ${seconds} s")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_media_stop, "Stoppen", stopPending)
    }

    private fun showExpiredNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_pause)
            .setContentTitle("Einschlaf-Timer abgelaufen")
            .setContentText("Die Wiedergabe wurde automatisch gestoppt.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID + 1, notification)
    }

    private fun persistState(active: Boolean, endTime: Long, durationMs: Long) {
        sharedPreferences.edit()
            .putBoolean(KEY_ACTIVE, active)
            .putLong(KEY_END_TIME, endTime)
            .putLong(KEY_DURATION_MS, durationMs)
            .apply()
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Einschlaf-Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Zeigt den verbleibenden Einschlaf-Timer an"
                enableLights = false
                enableVibration = false
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START_TIMER = "de.entencenter.core.service.action.START_TIMER"
        const val ACTION_STOP_TIMER = "de.entencenter.core.service.action.STOP_TIMER"
        const val ACTION_CHECK_TIMER = "de.entencenter.core.service.action.CHECK_TIMER"
        const val EXTRA_DURATION_MS = "de.entencenter.core.service.extra.DURATION_MS"

        fun startTimer(context: Context, durationMs: Long) {
            val intent = Intent(context, SleepTimerService::class.java).apply {
                action = ACTION_START_TIMER
                putExtra(EXTRA_DURATION_MS, durationMs)
            }
            context.startService(intent)
        }

        fun stopTimer(context: Context) {
            val intent = Intent(context, SleepTimerService::class.java).apply {
                action = ACTION_STOP_TIMER
            }
            context.startService(intent)
        }

        fun checkTimer(context: Context) {
            val intent = Intent(context, SleepTimerService::class.java).apply {
                action = ACTION_CHECK_TIMER
            }
            context.startService(intent)
        }
    }
}

class PlayerConnection private constructor(context: Context) {

    private var player: Player? = null

    companion object {
        @Volatile private var instance: PlayerConnection? = null

        fun getInstance(context: Context): PlayerConnection {
            return instance ?: synchronized(this) {
                instance ?: PlayerConnection(context.applicationContext).also { instance = it }
            }
        }
    }

    fun setPlayer(player: Player?) {
        this.player = player
    }

    fun bindPlayer(player: Player) {
        this.player = player
    }

    fun unbindPlayer() {
        this.player = null
    }

    val controller: Player?
        get() = player
}
