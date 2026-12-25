package de.entencenter.core.data.livetv.local.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "epg_program",
    indices = [
        Index(value = ["channel_id"]),
        Index(value = ["provider_id", "epg_id"]),
        Index(value = ["start_time"]),
        Index(value = ["end_time"]),
        Index(value = ["channel_id", "start_time", "end_time"])
    ]
)
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val channelId: String,
    val providerId: String,
    val epgId: String,

    val title: String,
    val description: String? = null,
    val category: String? = null,

    val startTime: Long,
    val endTime: Long,

    val isLive: Boolean = false,

    val progress: Int = 0,

    val updatedAt: Long = System.currentTimeMillis()
)
