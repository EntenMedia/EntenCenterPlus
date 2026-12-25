package de.entencenter.core.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelection
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

data class PlaybackState(
    val state: Int,
    val isPlaying: Boolean,
    val currentPositionMs: Long,
    val durationMs: Long,
    val mediaId: String?,
    val mediaTitle: String?
)

data class TrackInfo(
    val type: Int,
    val index: Int,
    val groupIndex: Int,
    val name: String?,
    val language: String?,
    val selected: Boolean
)

data class Bookmark(
    val id: String,
    val mediaId: String,
    val timestampMs: Long,
    val title: String?,
    val createdAt: Long
)

data class SleepTimerState(
    val isActive: Boolean,
    val remainingMinutes: Int,
    val totalMinutes: Int
)

data class EqualizerBandSettings(
    val bandIndex: Int,
    val frequencyHz: Int,
    val gain: Float
)

interface PlayerRepository {
    val player: ExoPlayer
    val playbackState: StateFlow<PlaybackState>
    val currentPosition: StateFlow<Long>
    val duration: StateFlow<Long>
    val availableAudioTracks: StateFlow<List<TrackInfo>>
    val availableSubtitleTracks: StateFlow<List<TrackInfo>>
    val currentAudioTrack: StateFlow<TrackInfo?>
    val currentSubtitleTrack: StateFlow<TrackInfo?>
    val isPlaying: StateFlow<Boolean>
    val sleepTimer: StateFlow<SleepTimerState>

    fun setMediaItem(item: MediaItem, startPositionMs: Long = 0)
    fun setMediaItems(items: List<MediaItem>, startIndex: Int = 0, startPositionMs: Long = 0)
    fun prepare()
    fun play()
    fun pause()
    fun stop()
    fun release()
    fun seekTo(positionMs: Long)
    fun seekToDefaultPosition(mediaId: String)
    fun setPlaybackSpeed(speed: Float)
    fun setVolume(left: Float, right: Float)
    fun setAudioTrack(index: Int)
    fun setSubtitleTrack(index: Int)
    fun addSubtitleSidecar(uri: Uri, mimeType: String, language: String, label: String?)
    fun addBookmark(mediaId: String, timestampMs: Long, title: String?): String
    fun removeBookmark(bookmarkId: String)
    fun getBookmarks(mediaId: String): Flow<List<Bookmark>>
    fun skipIntro(mediaId: String, introEndMs: Long)
    fun nextEpisode()
    fun setEqualizerEnabled(enabled: Boolean)
    fun setEqualizerBand(bandIndex: Int, gain: Float)
    fun getEqualizerSettings(): List<EqualizerBandSettings>
    fun setReplayGain(enabled: Boolean)
    fun setCrossfade(enabled: Boolean, durationMs: Long)
    fun setNightMode(enabled: Boolean)
    fun setEndlessMix(enabled: Boolean)
    fun setUpscaling(enabled: Boolean)
    fun setRotation(degrees: Int)
    fun takeScreenshot(): Bitmap?
    fun loadLyrics(mediaId: String): Flow<String?>
    fun setSleepTimer(minutes: Int)
    fun cancelSleepTimer()
    fun addListener(listener: Player.Listener)
    fun removeListener(listener: Player.Listener)
}

class PlayerRepositoryImpl(private val context: Context) : PlayerRepository {

    private val player = ExoPlayer.Builder(context).build()
    private val trackSelector = DefaultTrackSelector(context)
    private val _playbackState = MutableStateFlow(PlaybackState(C.STATE_IDLE, false, 0, 0, null, null))
    private val _currentPosition = MutableStateFlow(0L)
    private val _duration = MutableStateFlow(0L)
    private val _availableAudioTracks = MutableStateFlow(emptyList<TrackInfo>())
    private val _availableSubtitleTracks = MutableStateFlow(emptyList<TrackInfo>())
    private val _currentAudioTrack = MutableStateFlow<TrackInfo?>(null)
    private val _currentSubtitleTrack = MutableStateFlow<TrackInfo?>(null)
    private val _isPlaying = MutableStateFlow(false)
    private val _sleepTimer = MutableStateFlow(SleepTimerState(false, 0, 0))

    private val bookmarks = ConcurrentHashMap<String, MutableList<Bookmark>>()
    private val mediaPositions = ConcurrentHashMap<String, Long>()
    private val equalizerBands = ConcurrentHashMap<Int, Float>()
    private var replayGainEnabled = false
    private var crossfadeEnabled = false
    private var crossfadeDurationMs = 0L
    private var nightModeEnabled = false
    private var endlessMixEnabled = false
    private var upscalingEnabled = false
    private var rotationDegrees = 0
    private var currentMediaId: String? = null
    private var sleepTimerJob: Job? = null
    private val listeners = CopyOnWriteArrayList<Player.Listener>()
    private val handler = Handler(Looper.getMainLooper())

    init {
        player.trackSelector = trackSelector
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                _playbackState.value = _playbackState.value.copy(
                    state = state,
                    currentPositionMs = player.currentPosition,
                    durationMs = player.duration,
                    isPlaying = player.isPlaying,
                    mediaId = currentMediaId ?: player.currentMediaItem?.mediaId,
                    mediaTitle = player.currentMediaItem?.title
                )
                _isPlaying.value = player.isPlaying
                _currentPosition.value = player.currentPosition
                _duration.value = player.duration
                for (listener in listeners) {
                    listener.onPlaybackStateChanged(state)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
                for (listener in listeners) {
                    listener.onIsPlayingChanged(isPlaying)
                }
            }

            override fun onPositionDiscontinuity(reason: Int) {
                _currentPosition.value = player.currentPosition
                _duration.value = player.duration
                for (listener in listeners) {
                    listener.onPositionDiscontinuity(reason)
                }
            }

            override fun onTracksChanged(
                trackGroups: Array<out TrackGroup>,
                trackSelections: Array<out TrackSelection>
            ) {
                updateTrackInfos()
                for (listener in listeners) {
                    listener.onTracksChanged(trackGroups, trackSelections)
                }
            }
        })
    }

    override val player: ExoPlayer get() = player

    override val playbackState: StateFlow<PlaybackState> get() = _playbackState
    override val currentPosition: StateFlow<Long> get() = _currentPosition
    override val duration: StateFlow<Long> get() = _duration
    override val availableAudioTracks: StateFlow<List<TrackInfo>> get() = _availableAudioTracks
    override val availableSubtitleTracks: StateFlow<List<TrackInfo>> get() = _availableSubtitleTracks
    override val currentAudioTrack: StateFlow<TrackInfo?> get() = _currentAudioTrack
    override val currentSubtitleTrack: StateFlow<TrackInfo?> get() = _currentSubtitleTrack
    override val isPlaying: StateFlow<Boolean> get() = _isPlaying
    override val sleepTimer: StateFlow<SleepTimerState> get() = _sleepTimer

    override fun setMediaItem(item: MediaItem, startPositionMs: Long = 0) {
        currentMediaId = item.mediaId
        player.setMediaItem(item, startPositionMs)
        player.prepare()
        _currentPosition.value = player.currentPosition
        _duration.value = player.duration
        updateTrackInfos()
    }

    override fun setMediaItems(items: List<MediaItem>, startIndex: Int = 0, startPositionMs: Long = 0) {
        currentMediaId = items.getOrNull(startIndex)?.mediaId
        player.setMediaItems(items, startIndex, startPositionMs)
        player.prepare()
        _currentPosition.value = player.currentPosition
        _duration.value = player.duration
        updateTrackInfos()
    }

    override fun prepare() {
        player.prepare()
    }

    override fun play() {
        player.play()
    }

    override fun pause() {
        saveCurrentPosition()
        player.pause()
    }

    override fun stop() {
        saveCurrentPosition()
        player.stop()
    }

    override fun release() {
        sleepTimerJob?.cancel()
        player.release()
    }

    override fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
    }

    override fun seekToDefaultPosition(mediaId: String) {
        val saved = mediaPositions[mediaId]
        if (saved != null) {
            player.seekTo(saved)
        } else {
            player.seekTo(0)
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun setVolume(left: Float, right: Float) {
        player.setVolume((left + right) / 2f)
    }

    override fun setAudioTrack(index: Int) {
        val tracks = _availableAudioTracks.value
        if (index >= 0 && index < tracks.size) {
            _currentAudioTrack.value = tracks[index]
        }
    }

    override fun setSubtitleTrack(index: Int) {
        val tracks = _availableSubtitleTracks.value
        if (index >= 0 && index < tracks.size) {
            _currentSubtitleTrack.value = tracks[index]
        }
    }

    override fun addSubtitleSidecar(uri: Uri, mimeType: String, language: String, label: String?) {
        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(mimeType)
            .setLanguage(language)
            .setLabel(label)
            .build()
        player.addSubtitle(subtitleConfig)
        updateTrackInfos()
    }

    override fun addBookmark(mediaId: String, timestampMs: Long, title: String?): String {
        val id = java.util.UUID.randomUUID().toString()
        val bookmark = Bookmark(id, mediaId, timestampMs, title, System.currentTimeMillis())
        bookmarks.computeIfAbsent(mediaId) { mutableListOf() }.add(bookmark)
        return id
    }

    override fun removeBookmark(bookmarkId: String) {
        bookmarks.values.forEach { list ->
            list.removeIf { it.id == bookmarkId }
        }
    }

    override fun getBookmarks(mediaId: String): Flow<List<Bookmark>> = flow {
        val list = bookmarks[mediaId]?.toList() ?: emptyList()
        emit(list.sortedBy { it.timestampMs })
    }.flowOn(Dispatchers.Default)

    override fun skipIntro(mediaId: String, introEndMs: Long) {
        player.seekTo(introEndMs)
    }

    override fun nextEpisode() {
        player.seekToNextMediaItem()
    }

    override fun setEqualizerEnabled(enabled: Boolean) {
        // Equalizer-Zustand wird über die Band-Gains geste
