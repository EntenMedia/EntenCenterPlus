package de.entencenter.core.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "playback_position",
    indices = [
        Index(value = ["profile_id", "media_item_id"], unique = true),
        Index(value = ["nas_id"]),
        Index(value = ["device_id"]),
        Index(value = ["last_updated"])
    ]
)
data class PlaybackPosition(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "nas_id")
    val nasId: String,

    @ColumnInfo(name = "profile_id")
    val profileId: String,

    @ColumnInfo(name = "media_item_id")
    val mediaItemId: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "position_ms")
    val positionMs: Long = 0L,

    @ColumnInfo(name = "duration_ms")
    val durationMs: Long = 0L,

    @ColumnInfo(name = "playback_state")
    val playbackState: PlaybackState = PlaybackState.STOPPED,

    @ColumnInfo(name = "last_updated")
    val lastUpdated: Date = Date(),

    @ColumnInfo(name = "playback_speed")
    val playbackSpeed: Float = 1.0f,

    @ColumnInfo(name = "audio_track_index")
    val audioTrackIndex: Int = -1,

    @ColumnInfo(name = "subtitle_track_index")
    val subtitleTrackIndex: Int = -1,

    @ColumnInfo(name = "chapter_index")
    val chapterIndex: Int = -1,

    @ColumnInfo(name = "is_live")
    val isLive: Boolean = false,

    @ColumnInfo(name = "is_bookmark")
    val isBookmark: Boolean = false
) {

    fun progressPercent: Float {
        return if (durationMs > 0) {
            (positionMs.toFloat() / durationMs.toFloat() * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
    }

    fun remainingMs: Long {
        return if (durationMs > 0) durationMs - positionMs else 0L
    }

    fun isNearlyCompleted: Boolean {
        return durationMs > 0 && positionMs >= durationMs - 5000
    }

    fun copyWithPosition(
        positionMs: Long,
        playbackState: PlaybackState,
        lastUpdated: Date = Date()
    ): PlaybackPosition {
        return copy(
            positionMs = positionMs,
            playbackState = playbackState,
            lastUpdated = lastUpdated
        )
    }
}

enum class PlaybackState {
    IDLE,
    PLAYING,
    PAUSED,
    STOPPED,
    COMPLETED,
    BUFFERING,
    ERROR
}
