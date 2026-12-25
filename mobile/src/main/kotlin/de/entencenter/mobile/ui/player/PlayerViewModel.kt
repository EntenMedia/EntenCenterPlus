package de.entencenter.mobile.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.AudioTrackInfo
import de.entencenter.core.data.model.Bookmark
import de.entencenter.core.data.model.Chapter
import de.entencenter.core.data.model.PlaybackItem
import de.entencenter.core.data.model.PlayerState
import de.entencenter.core.data.model.SubtitleTrackInfo
import de.entencenter.core.data.repository.PlayerRepository
import de.entencenter.core.domain.usecase.AddBookmarkUseCase
import de.entencenter.core.domain.usecase.ChangeAudioTrackUseCase
import de.entencenter.core.domain.usecase.ChangeSubtitleTrackUseCase
import de.entencenter.core.domain.usecase.CaptureScreenshotUseCase
import de.entencenter.core.domain.usecase.EndlessMixUseCase
import de.entencenter.core.domain.usecase.PlayMediaUseCase
import de.entencenter.core.domain.usecase.RotateVideoUseCase
import de.entencenter.core.domain.usecase.SeekMediaUseCase
import de.entencenter.core.domain.usecase.SetCrossfadeUseCase
import de.entencenter.core.domain.usecase.SetEqualizerUseCase
import de.entencenter.core.domain.usecase.SetPlaybackSpeedUseCase
import de.entencenter.core.domain.usecase.SetReplayGainUseCase
import de.entencenter.core.domain.usecase.SkipIntroUseCase
import de.entencenter.core.domain.usecase.StopMediaUseCase
import de.entencenter.core.domain.usecase.ToggleSleepTimerUseCase
import de.entencenter.core.service.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val playerState: PlayerState? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentItem: PlaybackItem? = null,
    val title: String = "",
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList(),
    val currentAudioTrack: AudioTrackInfo? = null,
    val currentSubtitleTrack: SubtitleTrackInfo? = null,
    val chapters: List<Chapter> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val playbackSpeed: Float = 1.0f,
    val isSleepTimerActive: Boolean = false,
    val sleepTimerRemainingSeconds: Long = 0,
    val equalizerEnabled: Boolean = false,
    val crossfadeEnabled: Boolean = false,
    val replayGainEnabled: Boolean = false,
    val error: String? = null,
    val isLoading: Boolean = false
)

class PlayerViewModel @Inject constructor(
    application: Application,
    private val playerConnection: PlayerConnection,
    private val playerRepository: PlayerRepository,
    private val playMediaUseCase: PlayMediaUseCase,
    private val stopMediaUseCase: StopMediaUseCase,
    private val seekMediaUseCase: SeekMediaUseCase,
    private val changeAudioTrackUseCase: ChangeAudioTrackUseCase,
    private val changeSubtitleTrackUseCase: ChangeSubtitleTrackUseCase,
    private val setPlaybackSpeedUseCase: SetPlaybackSpeedUseCase,
    private val addBookmarkUseCase: AddBookmarkUseCase,
    private val skipIntroUseCase: SkipIntroUseCase,
    private val toggleSleepTimerUseCase: ToggleSleepTimerUseCase,
    private val setEqualizerUseCase: SetEqualizerUseCase,
    private val setCrossfadeUseCase: SetCrossfadeUseCase,
    private val setReplayGainUseCase: SetReplayGainUseCase,
    private val captureScreenshotUseCase: CaptureScreenshotUseCase,
    private val rotateVideoUseCase: RotateVideoUseCase,
    private val endlessMixUseCase: EndlessMixUseCase
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var currentPlaybackItem: PlaybackItem? = null

    init {
        viewModelScope.launch {
            playerConnection.observePlayerState().collect { state ->
                _uiState.update { current ->
                    current.copy(
                        playerState = state,
                        isPlaying = state?.isPlaying ?: false,
                        isBuffering = state?.isBuffering ?: false,
                        error = state?.errorMessage
                    )
                }
            }
        }

        viewModelScope.launch {
            playerConnection.observeCurrentItem().collect { item ->
                currentPlaybackItem = item
                _uiState.update { it.copy(
                    currentItem = item,
                    title = item?.title ?: ""
                ) }
            }
        }

        viewModelScope.launch {
            playerConnection.observePosition().collect { position ->
                _uiState.update { it.copy(positionMs = position) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeDuration().collect { duration ->
                _uiState.update { it.copy(durationMs = duration) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeAudioTracks().collect { tracks ->
                _uiState.update { it.copy(audioTracks = tracks) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeSubtitleTracks().collect { tracks ->
                _uiState.update { it.copy(subtitleTracks = tracks) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeCurrentAudioTrack().collect { track ->
                _uiState.update { it.copy(currentAudioTrack = track) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeCurrentSubtitleTrack().collect { track ->
                _uiState.update { it.copy(currentSubtitleTrack = track) }
            }
        }

        viewModelScope.launch {
            playerConnection.observePlaybackSpeed().collect { speed ->
                _uiState.update { it.copy(playbackSpeed = speed) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeSleepTimer().collect { (active, remaining) ->
                _uiState.update {
                    it.copy(
                        isSleepTimerActive = active,
                        sleepTimerRemainingSeconds = remaining
                    )
                }
            }
        }

        viewModelScope.launch {
            playerConnection.observeEqualizerState().collect { enabled ->
                _uiState.update { it.copy(equalizerEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeCrossfadeState().collect { enabled ->
                _uiState.update { it.copy(crossfadeEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            playerConnection.observeReplayGainState().collect { enabled ->
                _uiState.update { it.copy(replayGainEnabled = enabled) }
            }
        }
    }

    fun play(item: PlaybackItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            currentPlaybackItem = item
            try {
                playMediaUseCase.execute(item)
                _uiState.update { it.copy(isLoading = false, currentItem = item, title = item.title) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Wiedergabe konnte nicht gestartet werden"
                    )
                }
            }
        }
    }

    fun stop() {
        viewModelScope.launch {
            try {
                stopMediaUseCase.execute()
            } catch (e: Exception) {
                // Player wurde bereits gestoppt oder ist nicht initialisiert
            }
            currentPlaybackItem = null
            _uiState.update {
                it.copy(
                    playerState = null,
                    isPlaying = false,
                    isBuffering = false,
                    currentItem = null,
                    title = "",
                    positionMs = 0,
                    durationMs = 0
                )
            }
        }
    }

    fun onPlayPause() {
        viewModelScope.launch {
            if (_uiState.value.isPlaying) {
                try {
                    stopMediaUseCase.execute()
                } catch (e: Exception) {
                    // Ignorieren, falls bereits gestoppt
                }
            } else {
                currentPlaybackItem?.let { item ->
                    try {
                        playMediaUseCase.execute(item)
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(error = e.message ?: "Wiedergabe konnte nicht fortgesetzt werden")
                        }
                    }
                }
            }
        }
    }

    fun onSeekBackward(seconds: Long = 10) {
        viewModelScope.launch {
            val currentPos = _uiState.value.positionMs
            val newPos = (currentPos - seconds * 1000).coerceAtLeast(0)
            seekMediaUseCase.execute(newPos)
        }
    }

    fun onSeekForward(seconds: Long = 10) {
        viewModelScope.launch {
            val currentPos = _uiState.value.positionMs
            val duration = _uiState.value.durationMs
            val newPos = (currentPos + seconds * 1000).coerceAtMost(duration)
            seekMediaUseCase.execute(newPos)
        }
    }

    fun onClosePlayer() {
        stop()
    }

    fun seek(positionMs: Long) {
        viewModelScope.launch {
            seekMediaUseCase.execute(positionMs)
        }
    }

    fun changeAudioTrack(track: AudioTrackInfo) {
        viewModelScope.launch {
            changeAudioTrackUseCase.execute(track)
        }
    }

    fun changeSubtitleTrack(track: SubtitleTrackInfo?) {
        viewModelScope.launch {
            changeSubtitleTrackUseCase.execute(track)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            setPlaybackSpeedUseCase.execute(speed)
            _uiState.update { it.copy(playbackSpeed = speed) }
        }
    }

    fun addBookmark(positionMs: Long, note: String? = null) {
        viewModelScope.launch {
            currentPlaybackItem?.let { item ->
                addBookmarkUseCase.execute(item, positionMs, note)
            }
        }
    }

    fun skipIntro() {
        viewModelScope.launch {
            skipIntroUseCase.execute()
        }
    }

    fun toggleSleepTimer(seconds: Long? = null) {
        viewModelScope.launch {
            toggleSleepTimerUseCase.execute(seconds)
        }
    }

    fun setEqualizer(enabled: Boolean, bandLevels: FloatArray? = null) {
        viewModelScope.launch {
            setEqualizerUseCase.execute(enabled, bandLevels)
            _uiState.update { it.copy(equalizerEnabled = enabled) }
        }
    }

    fun setCrossfade(enabled: Boolean, durationMs: Long = 0) {
        viewModelScope.launch {
            setCrossfadeUseCase.execute(enabled, durationMs)
            _uiState.update { it.copy(crossfadeEnabled = enabled) }
        }
    }

    fun setReplayGain(enabled: Boolean) {
        viewModelScope.launch {
            setReplayGainUseCase.execute(enabled)
            _uiState.update { it.copy(replayGainEnabled = enabled) }
        }
    }

    fun captureScreenshot() {
        viewModelScope.launch {
            captureScreenshotUseCase.execute()
        }
    }

    fun rotateVideo(degrees: Int) {
        viewModelScope.launch {
            rotateVideoUseCase.execute(degrees)
        }
    }

    fun createEndlessMix() {
        viewModelScope.launch {
            endlessMixUseCase.execute()
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        // Der Player läuft im Foreground-Service weiter und wird hier nicht gestoppt.
    }
}
