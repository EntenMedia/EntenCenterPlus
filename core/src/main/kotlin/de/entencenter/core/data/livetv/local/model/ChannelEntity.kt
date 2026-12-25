package de.entencenter.core.data.livetv.local.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["channelId"], unique = true),
        Index(value = ["providerId"]),
        Index(value = ["isHidden"]),
        Index(value = ["sortPosition"])
    ]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val channelId: String,
    val providerId: String,
    val name: String,
    val logoUrl: String? = null,
    val group: String? = null,
    val sortPosition: Int = 0,
    val isHidden: Boolean = false,
    val epgId: String? = null,
    val streamReference: String? = null,
    val isCustom: Boolean = false,
    val playlistId: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
