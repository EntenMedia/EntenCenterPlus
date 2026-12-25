package de.entencenter.core.player

import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.video.VideoSize

typealias PlayerEventListenerCallback = (PlayerEvent) -> Unit

sealed class PlayerEvent {
    object Playing : PlayerEvent()
    object Paused : PlayerEvent()
    object Stopped : PlayerEvent()
    object Completed : PlayerEvent()
    data class PositionChanged(val positionMs: Long) : PlayerEvent()
    data class MediaItemChanged(val mediaItem: Player.MediaItem?, val reason: Int) : PlayerEvent()
    data class TimelineChanged(val timeline: Timeline, val reason: Int) : PlayerEvent()
    data class PlaybackStateChanged(val state: Int) : PlayerEvent()
    data class PlaybackParametersChanged(val params: androidx.media3.common.PlaybackParameters) : PlayerEvent()
    data class TrackSelectionChanged(val parameters: androidx.media3.common.track.TrackSelectionParameters) : PlayerEvent()
    data class VideoSizeChanged(val size: VideoSize) : PlayerEvent()
    data class IsPlayingChanged(val isPlaying: Boolean) : PlayerEvent()
    data class PlayWhenReadyChanged(val playWhenReady: Boolean) : PlayerEvent()
    data class RepeatModeChanged(val repeatMode: Int) : PlayerEvent()
    data class ShuffleModeEnabledChanged(val shuffleModeEnabled: Boolean) : PlayerEvent()
    data class PlayerError(val exception: androidx.media3.common.PlaybackException) : PlayerEvent()
    data class AudioAttributesChanged(val attributes: androidx.media3.common.AudioAttributes) : PlayerEvent()
    data class DeviceInfoChanged(val deviceInfo: androidx.media3.common.DeviceInfo) : PlayerEvent()
    data class MetadataChanged(val metadata: androidx.media3.common.Metadata) : PlayerEvent()
    data class VolumeChanged(val volume: Float) : PlayerEvent()
    data class DeviceVolumeChanged(val volume: Float) : PlayerEvent()
}

class PlayerEventListener(
    private val player: Player,
    private val callback: PlayerEventListenerCallback
) : Player.Listener {

    override fun onEvents(player: Player, events: Int) {
        if ((events and Player.EVENT_PLAYBACK_STATE_CHANGED) != 0) {
            callback(PlayerEvent.PlaybackStateChanged(player.playbackState))
        }
        if ((events and Player.EVENT_PLAY_WHEN_READY_CHANGED) != 0) {
            callback(PlayerEvent.PlayWhenReadyChanged(player.playWhenReady))
        }
        if ((events and Player.EVENT_IS_PLAYING_CHANGED) != 0) {
            callback(PlayerEvent.IsPlayingChanged(player.isPlaying))
        }
        if ((events and Player.EVENT_REPEAT_MODE_CHANGED) != 0) {
            callback(PlayerEvent.RepeatModeChanged(player.repeatMode))
        }
        if ((events and Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED) != 0) {
            callback(PlayerEvent.ShuffleModeEnabledChanged(player.shuffleModeEnabled))
        }
        if ((events and Player.EVENT_PLAYBACK_PARAMETERS_CHANGED) != 0) {
            callback(PlayerEvent.PlaybackParametersChanged(player.playbackParameters))
        }
        if ((events and Player.EVENT_AUDIO_ATTRIBUTES_CHANGED) != 0) {
            callback(PlayerEvent.AudioAttributesChanged(player.audioAttributes))
        }
        if ((events and Player.EVENT_DEVICE_INFO_CHANGED) != 0) {
            callback(PlayerEvent.DeviceInfoChanged(player.deviceInfo))
        }
        if ((events and Player.EVENT_DEVICE_VOLUME_CHANGED) != 0) {
            callback(PlayerEvent.DeviceVolumeChanged(player.deviceVolume))
        }
        if ((events and Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED) != 0) {
            callback(PlayerEvent.TrackSelectionChanged(player.trackSelectionParameters))
        }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        callback(PlayerEvent.TimelineChanged(timeline, reason))
    }

    override fun onMediaItemTransition(mediaItem: Player.MediaItem?, reason: Int) {
        callback(PlayerEvent.MediaItemChanged(mediaItem, reason))
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        callback(PlayerEvent.VideoSizeChanged(videoSize))
    }

    override fun onMetadata(metadata: androidx.media3.common.Metadata) {
        callback(PlayerEvent.MetadataChanged(metadata))
    }

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        callback(PlayerEvent.PlayerError(error))
    }

    override fun onVolumeChanged(volume: Float) {
        callback(PlayerEvent.VolumeChanged(volume))
    }
}
