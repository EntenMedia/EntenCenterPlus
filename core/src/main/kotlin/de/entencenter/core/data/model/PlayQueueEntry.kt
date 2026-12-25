package de.entencenter.core.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "play_queue_entries",
    indices = [
        Index(value = ["profile_id", "position"]),
        Index(value = ["media_item_id"]),
        Index(value = ["nas_id"])
    ]
)
data class PlayQueueEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "profile_id")
    val profileId: String,

    @ColumnInfo(name = "nas_id")
    val nasId: String,

    @ColumnInfo(name = "media_item_id")
    val mediaItemId: String,

    @ColumnInfo(name = "position")
    val position: Int,

    @ColumnInfo(name = "added_at")
    val addedAt: Date = Date(System.currentTimeMillis()),

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "media_type")
    val mediaType: String,

    @ColumnInfo(name = "poster_url")
    val posterUrl: String? = null,

    @ColumnInfo(name = "duration_ms")
    val durationMs: Long? = null,

    @ColumnInfo(name = "provider_id")
    val providerId: String? = null,

    @ColumnInfo(name = "external_id")
    val externalId: String? = null
)
