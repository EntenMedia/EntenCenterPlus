package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Entity(tableName = "bookmarks")
@Serializable
data class Bookmark(
    @PrimaryKey(autoGenerate = true)
    @SerialName("id")
    val id: Long = 0,

    @SerialName("mediaItemId")
    val mediaItemId: String,

    @SerialName("profileId")
    val profileId: String,

    @SerialName("nasId")
    val nasId: String,

    @SerialName("positionMs")
    val positionMs: Long,

    @SerialName("note")
    val note: String? = null,

    @SerialName("createdAt")
    val createdAt: Long = System.currentTimeMillis(),

    @SerialName("updatedAt")
    val updatedAt: Long = System.currentTimeMillis()
) {

    fun withNote(note: String?): Bookmark =
        copy(note = note, updatedAt = System.currentTimeMillis())

    fun withPosition(positionMs: Long): Bookmark =
        copy(positionMs = positionMs, updatedAt = System.currentTimeMillis())
}
