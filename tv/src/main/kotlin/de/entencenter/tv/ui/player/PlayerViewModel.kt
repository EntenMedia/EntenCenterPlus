package de.entencenter.tv.ui.player

import androidx.lifecycle.ViewModel
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.track.TrackGroup
import androidx.media3.common.track.TrackSelection
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioTrackInfo(
    val index: Int,
    val format: Format?,
    val isSelected: Boolean = false,
    val displayName: String = ""
)

data class SubtitleTrackInfo(
    val index: Int,
    val format: Format?,
    val isSelected: Boolean = false,
    val displayName: String = ""
)

data class PlayerState(
    val playbackState: Int = Player.STATE_IDLE,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedPercentage: Int = 0,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList(),
    val selectedAudioTrackIndex: Int = -1,
    val selectedSubtitleTrackIndex: Int = -1,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isShuffleEnabled: Boolean = false,
    val currentMediaItem: MediaItem? = null
)

class PlayerViewModel : ViewModel() {

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()
    val uiState: StateFlow<PlayerState> get() = playerState

    var player: ExoPlayer? = null
        set(value) {
            field?.removeListener(playerListener)
            field = value
            field?.addListener(playerListener)
            refreshState()
            refreshTracks()
            refreshPosition()
        }

    var mediaItem: MediaItem? = null
        private set

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
            _playerState.update { it.copy(
                playbackState = playbackState,
                isPlaying = playbackState == Player.STATE_READY && (player?.playWhenReady == true)
            )}
        }

        override fun onPositionDiscontinuity(
            oldPosition: Long,
            oldTimeMs: Long,
            newPosition: Long,
            newTimeMs: Long,
            @Player.DiscontinuityReason reason: Int
        ) {
            refreshPosition()
        }

        override fun onTracksChanged(tracks: List<TrackGroup>, trackSelections: List<TrackSelection>) {
            refreshTracks()
        }

        override fun onPlayerError(error: PlaybackException) {
            _playerState.update { it.copy(error = error.message, isLoading = false) }
        }

        override fun onIsLoadingChanged(isLoading: Boolean) {
            _playerState.update { it.copy(isLoading = isLoading) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _playerState.update { it.copy(playbackSpeed = playbackParameters.speed) }
        }

        override fun onRepeatModeChanged(@Player.RepeatMode repeatMode: Int) {
            _playerState.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _playerState.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
        }
    }

    fun setMediaItem(item: MediaItem, autoPlay: Boolean = true) {
        mediaItem = item
        player?.let { p ->
            p.setMediaItem(item)
            p.playWhenReady = autoPlay
            p.prepare()
        }
        _playerState.update { it.copy(currentMediaItem = item, error = null, isLoading = true) }
    }

    fun play() {
        player?.playWhenReady = true
        player?.play()
    }

    fun pause() {
        player?.playWhenReady = false
        player?.pause()
    }

    fun togglePlayback() {
        if (player?.playWhenReady == true) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    fun seekBy(deltaMs: Long) {
        val current = player?.currentPosition ?: 0L
        player?.seekTo(current + deltaMs)
    }

    fun setAudioTrack(index: Int) {
        player?.setAudioTrackIndex(index)
        refreshTracks()
    }

    fun setSubtitleTrack(index: Int) {
        player?.setTextTrackIndex(index)
        refreshTracks()
    }

    fun setPlaybackSpeed(speed: Float) {
        player?.setPlaybackSpeed(speed)
    }

    fun setRepeatMode(@Player.RepeatMode mode: Int) {
        player?.setRepeatMode(mode)
    }

    fun setShuffleEnabled(enabled: Boolean) {
        player?.setShuffleModeEnabled(enabled)
    }

    fun next() {
        player?.seekToNext()
    }

    fun previous() {
        player?.seekToPrevious()
    }

    fun stop() {
        player?.stop()
        _playerState.update { it.copy(playbackState = Player.STATE_IDLE, isPlaying = false) }
    }

    fun release() {
        player?.removeListener(playerListener)
        player?.release()
        player = null
        mediaItem = null
        _playerState.update { it.copy(PlayerState()) }
    }

    fun clearError() {
        _playerState.update { it.copy(error = null) }
    }

    fun dispose() {
        release()
    }

    private fun refreshState() {
        val p = player ?: return
        _playerState.update { it.copy(
            playbackState = p.playbackState,
            isPlaying = p.playWhenReady && p.playbackState == Player.STATE_READY,
            playbackSpeed = p.playbackParameters.speed,
            repeatMode = p.repeatMode,
            isShuffleEnabled = p.shuffleModeEnabled
        )}
    }

    private fun refreshPosition() {
        val p = player ?: return
        _playerState.update { it.copy(
            positionMs = p.currentPosition,
            durationMs = p.duration,
            bufferedPercentage = p.bufferedPercentage
        )}
    }

    private fun refreshTracks() {
        val p = player ?: return
        val currentTrackGroups = p.currentTrackGroups
        val currentTrackSelections = p.currentTrackSelections

        val audioTracks = mutableListOf<AudioTrackInfo>()
        var selectedAudio = -1
        var audioIndex = 0

        for (i in currentTrackGroups.indices) {
            val group = currentTrackGroups[i]
            val selection = currentTrackSelections[i] ?: continue
            for (j in 0 until group.length) {
                val format = group.getFormat(j)
                if (format.trackType == C.TRACK_TYPE_AUDIO) {
                    val isSelected = selection.isSelected(j)
                    audioTracks.add(AudioTrackInfo(
                        index = audioIndex,
                        format = format,
                        isSelected = isSelected,
                        displayName = format.language ?: format.id ?: "Audio $audioIndex"
                    ))
                    if (isSelected) selectedAudio = audioIndex
                    audioIndex++
                }
            }
        }

        val subtitleTracks = mutableListOf<SubtitleTrackInfo>()
        var selectedSubtitle = -1
        var subtitleIndex = 0

        for (i in currentTrackGroups.indices) {
            val group = currentTrackGroups[i]
            val selection = currentTrackSelections[i] ?: continue
            for (j in 0 until group.length) {
                val format = group.getFormat(j)
                if (format.trackType == C.TRACK_TYPE_TEXT) {
                    val isSelected = selection.isSelected(j)
                    subtitleTracks.add(SubtitleTrackInfo(
                        index = subtitleIndex,
                        format = format,
                        isSelected = isSelected,
                        displayName = format.language ?: format.id ?: "Subtitle $subtitleIndex"
                    ))
                    if (isSelected) selectedSubtitle = subtitleIndex
                    subtitleIndex++
                }
            }
        }

        _playerState.update { it.copy(
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            selectedAudioTrackIndex = selectedAudio,
            selectedSubtitleTrackIndex = selectedSubtitle
        )}
    }

    override fun onCleared() {
        release()
        super.onCleared()
    }
}
