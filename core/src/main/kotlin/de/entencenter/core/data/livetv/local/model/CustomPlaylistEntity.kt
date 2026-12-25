package de.entencenter.core.data.livetv.local.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "custom_m3u_playlist",
    indices = [
        Index(value = ["nas_id", "profile_id", "name"], unique = true),
        Index(value = ["nas_id", "profile_id"]),
        Index(value = ["is_enabled"])
    ]
)
data class CustomPlaylistEntity(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "nas_id")
    val nasId: String,

    @ColumnInfo(name = "profile_id")
    val profileId: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "url")
    val url: String? = null,

    @ColumnInfo(name = "local_file_path")
    val localFilePath: String? = null,

    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,

    @ColumnInfo(name = "is_auto_reload")
    val isAutoReload: Boolean = false,

    @ColumnInfo(name = "reload_interval_minutes")
    val reloadIntervalMinutes: Int = 60,

    @ColumnInfo(name = "auto_reload_interval_minutes")
    val autoReloadIntervalMinutes: Int = 60,

    @ColumnInfo(name = "epg_url")
    val epgUrl: String? = null,

    @ColumnInfo(name = "epg_tvg_id_mapping")
    val epgTvgIdMapping: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    var updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "last_synced_at")
    var lastSyncedAt: Long? = null,

    @ColumnInfo(name = "version")
    var version: Long = 1,

    @ColumnInfo(name = "checksum")
    var checksum: String? = null
)
