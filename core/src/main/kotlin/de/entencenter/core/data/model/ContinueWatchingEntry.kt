package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Entity(tableName = "continue_watching_entries")
@Serializable
data class ContinueWatchingEntry(
    @PrimaryKey
    @SerialName("id") val id: String,
    @SerialName("profile_id") val profileId: String,
    @SerialName("nas_id") val nasId: String?,
    @SerialName("media_item_id") val mediaItemId: String,
    @SerialName("media_type") val mediaType: MediaType,
    @SerialName("title") val title: String,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("position_ms") val positionMs: Long = 0,
    @SerialName("duration_ms") val durationMs: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis()
) {

    val progressPercent: Float
        get() = if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs) * 100f

    val isCompleted: Boolean
        get() = durationMs > 0 && positionMs >= durationMs - 60_000

    fun withPosition(positionMs: Long, updatedAt: Long = System.currentTimeMillis()): ContinueWatchingEntry =
        copy(positionMs = positionMs, updatedAt = updatedAt)

    fun markCompleted(): ContinueWatchingEntry =
        copy(positionMs = durationMs, updatedAt = System.currentTimeMillis())

    companion object {
        fun create(
            profileId: String,
            nasId: String?,
            mediaItemId: String,
            mediaType: MediaType,
            title: String,
            posterPath: String? = null,
            positionMs: Long = 0,
            durationMs: Long = 0
        ): ContinueWatchingEntry {
            val now = System.currentTimeMillis()
            return ContinueWatchingEntry(
                id = java.util.UUID.randomUUID().toString(),
                profileId = profileId,
                nasId = nasId,
                mediaItemId = mediaItemId,
                mediaType = mediaType,
                title = title,
                posterPath = posterPath,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = now,
                createdAt = now
            )
        }
    }
}
