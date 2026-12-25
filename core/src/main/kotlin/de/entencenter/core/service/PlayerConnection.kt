package de.entencenter.core.service

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Verbindungsverwaltung zwischen UI und [PlayerService] über einen [MediaController].
 *
 * Stellt den Service-Connection zum Medienwiedergabe-Dienst her, verwaltet den
 * Lebenszyklus des [MediaController] und stellt den aktuellen Verbindungszustand
 * als [StateFlow] bereit. Alle Aufrufe sind threadsicher und können aus der UI
 * sowie aus Hintergrund-Coroutinen erfolgen.
 */
sealed class PlayerConnectionState {
    object Disconnected : PlayerConnectionState()
    object Connecting : PlayerConnectionState()
    data class Connected(val controller: MediaController) : PlayerConnectionState()
    data class Error(val throwable: Throwable) : PlayerConnectionState()
}

interface PlayerConnectionListener {
    fun onConnected(controller: MediaController)
    fun onDisconnected()
    fun onConnectionFailed(throwable: Throwable)
    fun onPlayerStateChanged(@Player.State state: Int, positionMs: Long, durationMs: Long)
}

class PlayerConnection private constructor(
    private val context: Context,
    private val serviceComponent: ComponentName,
    private val scope: CoroutineScope,
    private val executor: ExecutorService
) {

    private val _connectionState = MutableStateFlow<PlayerConnectionState>(PlayerConnectionState.Disconnected)
    val connectionState: StateFlow<PlayerConnectionState> = _connectionState.asStateFlow()

    private var mediaController: MediaController? = null
    private var connectionCallback: MediaController.ConnectionCallback? = null
    private var playerListener: Player.Listener? = null
    private var connectionJob: Job? = null
    private var listener: PlayerConnectionListener? = null

    /**
     * Baut die Verbindung zum PlayerService auf. Ruft [listener] bei Erfolg oder Fehler.
     * Mehrfache Aufrufe während einer bestehenden oder laufenden Verbindung werden ignoriert.
     */
    fun connect(listener: PlayerConnectionListener? = null) {
        this.listener = listener
        if (_connectionState.value is PlayerConnectionState.Connected ||
            _connectionState.value is PlayerConnectionState.Connecting
        ) {
            return
        }

        _connectionState.value = PlayerConnectionState.Connecting
        connectionJob?.cancel()

        connectionJob = scope.launch {
            try {
                val callback = object : MediaController.ConnectionCallback() {
                    override fun onConnected(controller: MediaController) {
                        mediaController = controller
                        connectionCallback = this
                        attachPlayerListener(controller)
                        _connectionState.value = PlayerConnectionState.Connected(controller)
                        listener?.onConnected(controller)
                    }

                    override fun onDisconnected() {
                        detachPlayerListener()
                        mediaController = null
                        connectionCallback = null
                        _connectionState.value = PlayerConnectionState.Disconnected
                        listener?.onDisconnected()
                    }
                }
                connectionCallback = callback
                MediaController.Builder(context.applicationContext, serviceComponent)
                    .setConnectionCallback(callback, executor)
                    .build()
            } catch (e: Exception) {
                _connectionState.value = PlayerConnectionState.Error(e)
                listener?.onConnectionFailed(e)
            }
        }
    }

    /**
     * Trennt die Verbindung zum PlayerService und gibt den Controller frei.
     */
    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        releaseController()
        _connectionState.value = PlayerConnectionState.Disconnected
        listener?.onDisconnected()
    }

    private fun attachPlayerListener(controller: MediaController) {
        playerListener = object : Player.Listener {
            override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                val position = mediaController?.currentPosition ?: 0L
                val duration = mediaController?.duration ?: 0L
                listener?.onPlayerStateChanged(playbackState, position, duration)
            }

            override fun onPositionDiscontinuity(@Player.PositionDiscontinuityReason reason: Int) {
                val state = mediaController?.playbackState ?: Player.STATE_IDLE
                val position = mediaController?.currentPosition ?: 0L
                val duration = mediaController?.duration ?: 0L
                listener?.onPlayerStateChanged(state, position, duration)
            }
        }
        controller.addListener(playerListener!!)
    }

    private fun detachPlayerListener() {
        mediaController?.removeListener(playerListener)
        playerListener = null
    }

    private fun releaseController() {
        detachPlayerListener()
        mediaController?.release()
        mediaController = null
        connectionCallback = null
    }

    val isConnected: Boolean
        get() = _connectionState.value is PlayerConnectionState.Connected

    val controller: MediaController?
        get() = mediaController

    companion object {
        @Volatile
        private var INSTANCE: PlayerConnection? = null

        fun getInstance(
            context: Context,
            serviceComponent: ComponentName? = null,
            scope: CoroutineScope? = null,
            executor: ExecutorService? = null
        ): PlayerConnection {
            return INSTANCE ?: synchronized(this) {
                val resolvedComponent = serviceComponent
                    ?: ComponentName(context, PlayerService::class.java)
                val resolvedScope = scope ?: CoroutineScope(Dispatchers.Main.immediate)
                val resolvedExecutor = executor ?: Executors.newSingleThreadExecutor()
                val instance = PlayerConnection(
                    context.applicationContext,
                    resolvedComponent,
                    resolvedScope,
                    resolvedExecutor
                )
                INSTANCE = instance
                instance
            }
        }

        fun resetInstance() {
            INSTANCE?.disconnect()
            INSTANCE = null
        }
    }
}
