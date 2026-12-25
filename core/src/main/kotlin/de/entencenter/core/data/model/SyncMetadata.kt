package de.entencenter.core.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import java.util.UUID

/**
 * Room-Entity für den Synchronisationsstand pro NAS, Profil und Datentyp.
 * Speichert wann welche Daten zuletzt mit dem NAS abgeglichen wurden,
 * ob der Abgleich erfolgreich war und welche Versionsstände vorliegen.
 */
@Entity(
    tableName = "sync_metadata",
    primaryKeys = ["nas_id", "profile_id", "data_type"],
    indices = [
        Index(value = ["nas_id", "profile_id"]),
        Index(value = ["data_type"]),
        Index(value = ["last_sync_timestamp"])
    ]
)
data class SyncMetadata(
    @ColumnInfo(name = "nas_id") val nasId: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "data_type") val dataType: String,
    @ColumnInfo(name = "sync_id") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "last_sync_timestamp") var lastSyncTimestamp: Long = 0L,
    @ColumnInfo(name = "last_successful_sync_timestamp") var lastSuccessfulSyncTimestamp: Long = 0L,
    @ColumnInfo(name = "status") var status: String = SyncStatus.PENDING.value,
    @ColumnInfo(name = "version") var version: Long = 0L,
    @ColumnInfo(name = "checksum") var checksum: String? = null,
    @ColumnInfo(name = "item_count") var itemCount: Int = 0,
    @ColumnInfo(name = "error_message") var errorMessage: String? = null,
    @ColumnInfo(name = "last_conflict_count") var lastConflictCount: Int = 0,
    @ColumnInfo(name = "wal_sequence_number") var walSequenceNumber: Long = 0L,
    @ColumnInfo(name = "backup_created_before_change") var backupCreatedBeforeChange: Boolean = false
) {
    enum class SyncStatus(val value: String) {
        PENDING("PENDING"),
        IN_PROGRESS("IN_PROGRESS"),
        SUCCESS("SUCCESS"),
        FAILED("FAILED"),
        CONFLICT("CONFLICT")
    }

    fun isSynced(): Boolean = status == SyncStatus.SUCCESS.value

    fun hasConflict(): Boolean = lastConflictCount > 0 || status == SyncStatus.CONFLICT.value

    fun isOutdated(): Boolean = version == 0L
}
