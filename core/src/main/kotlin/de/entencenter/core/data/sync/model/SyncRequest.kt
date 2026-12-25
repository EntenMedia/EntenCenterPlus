package de.entencenter.core.data.sync.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Priorität einer Synchronisationsanfrage.
 */
@Serializable
enum class SyncPriority {
    @SerialName("low")
    LOW,
    @SerialName("normal")
    NORMAL,
    @SerialName("high")
    HIGH,
    @SerialName("critical")
    CRITICAL
}

/**
 * Datentyp, der synchronisiert werden soll.
 */
@Serializable
enum class SyncDataType {
    @SerialName("catalog")
    CATALOG,
    @SerialName("ratings")
    RATINGS,
    @SerialName("play_queue")
    PLAY_QUEUE,
    @SerialName("playback_position")
    PLAYBACK_POSITION,
    @SerialName("all")
    ALL
}

/**
 * Datenklasse für Synchronisationsanfragen (Profil, NAS, Datentyp, Priorität).
 *
 * Eine [SyncRequest] beschreibt, welche Daten für welches Profil auf welchem NAS
 * mit welcher Priorität synchronisiert werden sollen. Sie wird vom [SyncManager]
 * verarbeitet und kann an [CatalogSyncWorker] bzw. [PlaybackSyncWorker] übergeben
 * werden.
 */
@Serializable
data class SyncRequest(
    val id: String,
    val nasId: String,
    val profileId: String,
    val dataType: SyncDataType,
    val priority: SyncPriority,
    val timestamp: Long = System.currentTimeMillis(),
    val forceFullSync: Boolean = false,
    val metadata: Map<String, String>? = null
) {

    companion object {
        fun create(
            nasId: String,
            profileId: String,
            dataType: SyncDataType,
            priority: SyncPriority = SyncPriority.NORMAL,
            forceFullSync: Boolean = false,
            metadata: Map<String, String>? = null
        ): SyncRequest =
            SyncRequest(
                id = UUID.randomUUID().toString(),
                nasId = nasId,
                profileId = profileId,
                dataType = dataType,
                priority = priority,
                timestamp = System.currentTimeMillis(),
                forceFullSync = forceFullSync,
                metadata = metadata
            )
    }
}
