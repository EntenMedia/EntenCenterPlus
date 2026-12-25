package de.entencenter.core.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import kotlinx.serialization.Serializable

@Entity(
    tableName = "user_ratings",
    primaryKeys = ["profile_id", "media_id"],
    indices = [
        Index(value = ["profile_id"]),
        Index(value = ["media_id"]),
        Index(value = ["nas_id"]),
        Index(value = ["is_favorite"]),
        Index(value = ["is_seen"])
    ]
)
@Serializable
data class UserRating(
    @ColumnInfo(name = "profile_id")
    val profileId: String,

    @ColumnInfo(name = "media_id")
    val mediaId: String,

    @ColumnInfo(name = "nas_id")
    val nasId: String,

    @ColumnInfo(name = "rating")
    val rating: Int? = null,

    @ColumnInfo(name = "rating_at")
    val ratingAt: Long? = null,

    @ColumnInfo(name = "is_seen")
    val isSeen: Boolean = false,

    @ColumnInfo(name = "seen_at")
    val seenAt: Long? = null,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "favorite_at")
    val favoriteAt: Long? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
