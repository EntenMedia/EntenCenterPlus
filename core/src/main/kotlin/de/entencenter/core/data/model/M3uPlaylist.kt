package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "m3u_playlist",
    indices = [Index(value = ["nasId", "profileId"])]
)
data class M3uPlaylist(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val urlOrPath: String,
    val isActive: Boolean = true,
    val epgUrl: String? = null,
    val reloadIntervalMinutes: Long = 0,
    val lastReloaded: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val nasId: String? = null,
    val profileId: String? = null
)
