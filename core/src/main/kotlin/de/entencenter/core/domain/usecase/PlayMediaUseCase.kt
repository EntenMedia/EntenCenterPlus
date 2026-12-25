package de.entencenter.core.domain.usecase

import android.content.Context
import android.content.Intent
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.PlaybackStateRepository
import de.entencenter.core.player.MediaSourceFactory
import de.entencenter.core.service.PlayerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface PlayerConnection {
    fun setMediaItem(mediaItem: MediaItem)
    fun play()
    fun pause()
}

class PlayMediaUseCase @Inject constructor(
    private val context: Context,
    private val playerConnection: PlayerConnection,
    private val mediaSourceFactory: MediaSourceFactory,
    private val playerRepository: PlaybackStateRepository
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playbackJob: Job? = null

    suspend fun execute(playbackItem: MediaItem) {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            withContext(Dispatchers.Main.immediate) {
                context.startForegroundService(Intent(context, PlayerService::class.java))
            }
            val mediaItem = mediaSourceFactory.createMediaItem(playbackItem)
            playerConnection.setMediaItem(mediaItem)
            playerConnection.play()
            playerRepository.saveCurrentPlaybackItem(playbackItem)
        }
    }

    suspend fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        playerConnection.pause()
        playerRepository.clearCurrentPlaybackItem()
    }

    fun release() {
        playbackJob?.cancel()
        playbackJob = null
        scope.cancel()
    }
}
