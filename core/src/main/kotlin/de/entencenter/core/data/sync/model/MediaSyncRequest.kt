package de.entencenter.core.data.sync.model

import de.entencenter.core.data.model.MediaItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromString
import kotlinx.serialization.json.encodeToString

/**
 * Art der Synchronisierungsänderung für Mediathek-Einträge.
 */
@Serializable
enum class SyncOperation {
    @SerialName("create") CREATE,
    @SerialName("update") UPDATE,
    @SerialName("delete") DELETE,
    @SerialName("watch_status") WATCH_STATUS,
    @SerialName("rating") RATING,
    @SerialName("watchlist") WATCHLIST,
    @SerialName("hidden") HIDDEN,
    @SerialName("play_position") PLAY_POSITION
}

/**
 * Strategie zur Konfliktauflösung bei gleichzeitigen Änderungen mehrerer Geräte.
 */
@Serializable
enum class ConflictResolution {
    @SerialName("client_wins") CLIENT_WINS,
    @SerialName("server_wins") SERVER_WINS,
    @SerialName("merge") MERGE,
    @SerialName("manual") MANUAL
}

/**
 * Anfrage zur Synchronisierung einer Mediathek-Änderung mit dem NAS.
 *
 * Eine [MediaSyncRequest] beschreibt eine einzelne Änderung an einem Medienobjekt
 * (z. B. gesehen markieren, Bewertung, Watchlist, Ausblenden oder Wiedergabeposition)
 * und wird über das Sync-Verfahren an das NAS übermittelt, damit alle Geräte
 * eines Nutzers denselben Stand haben.
 */
@Serializable
data class MediaSyncRequest(
    @SerialName("id")
    val id: String,

    @SerialName("operation")
    val operation: SyncOperation,

    @SerialName("media_item")
    val mediaItem: MediaItem?,

    @SerialName("profile_id")
    val profileId: String,

    @SerialName("nas_id")
    val nasId: String,

    @SerialName("device_id")
    val deviceId: String,

    @SerialName("timestamp_ms")
    val timestampMs: Long,

    @SerialName("client_version")
    val clientVersion: String? = null,

    @SerialName("checksum")
    val checksum: String? = null,

    @SerialName("conflict_resolution")
    val conflictResolution: ConflictResolution? = null
) {

    init {
        require(id.isNotBlank()) { "Sync-Anfrage-ID darf nicht leer sein" }
        require(profileId.isNotBlank()) { "Profil-ID darf nicht leer sein" }
        require(nasId.isNotBlank()) { "NAS-ID darf nicht leer sein" }
        require(deviceId.isNotBlank()) { "Geräte-ID darf nicht leer sein" }
        require(timestampMs > 0) { "Zeitstempel muss größer als 0 sein" }
    }

    /** Gibt true zurück, wenn die Anfrage eine Löschung darstellt. */
    val isDelete: Boolean
        get() = operation == SyncOperation.DELETE

    /** Gibt true zurück, wenn die Anfrage eine Erstellung oder Aktualisierung darstellt. */
    val isWrite: Boolean
        get() = operation == SyncOperation.CREATE || operation == SyncOperation.UPDATE

    /** Gibt true zurück, wenn die Anfrage nur einen Metadaten-Update ohne Medienobjekt darstellt. */
    val isMetadataOnly: Boolean
        get() = operation in listOf(
            SyncOperation.WATCH_STATUS,
            SyncOperation.RATING,
            SyncOperation.WATCHLIST,
            SyncOperation.HIDDEN,
            SyncOperation.PLAY_POSITION
        ) && mediaItem == null

    /** Gibt eine Kopie mit aktualisiertem Zeitstempel zurück. */
    fun withTimestamp(timestampMs: Long): MediaSyncRequest = copy(timestampMs = timestampMs)

    /** Gibt eine Kopie mit neuer Konfliktauflösung zurück. */
    fun withConflictResolution(resolution: ConflictResolution): MediaSyncRequest =
        copy(conflictResolution = resolution)

    fun toJson(): String = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): MediaSyncRequest =
            Json.decodeFromString(json)

        /** Erstellt eine Anfrage zum Erstellen oder Aktualisieren eines Medienobjekts. */
        fun create(
            id: String,
            operation: SyncOperation,
            mediaItem: MediaItem,
            profileId: String,
            nasId: String,
            deviceId: String,
            timestampMs: Long = System.currentTimeMillis(),
            clientVersion: String? = null,
            checksum: String? = null
        ): MediaSyncRequest = MediaSyncRequest(
            id = id,
            operation = operation,
            mediaItem = mediaItem,
            profileId = profileId,
            nasId = nasId,
            deviceId = deviceId,
            timestampMs = timestampMs,
            clientVersion = clientVersion,
            checksum = checksum
        )

        /** Erstellt eine Anfrage zum Löschen eines Medienobjekts. */
        fun delete(
            id: String,
            mediaItem: MediaItem?,
            profileId: String,
            nasId: String,
            deviceId: String,
            timestampMs: Long = System.currentTimeMillis()
        ): MediaSyncRequest = MediaSyncRequest(
            id = id,
            operation = SyncOperation.DELETE,
            mediaItem = mediaItem,
            profileId = profileId,
            nasId = nasId,
            deviceId = deviceId,
            timestampMs = timestampMs
        )

        /** Erstellt eine Anfrage für einen reinen Metadaten-Update (z. B. gesehen, Bewertung). */
        fun metadata(
            id: String,
            operation: SyncOperation,
            profileId: String,
            nasId: String,
            deviceId: String,
            timestampMs: Long = System.currentTimeMillis(),
            checksum: String? = null
        ): MediaSyncRequest = MediaSyncRequest(
            id = id,
            operation = operation,
            mediaItem = null,
            profileId = profileId,
            nasId = nasId,
            deviceId = deviceId,
            timestampMs = timestampMs,
            checksum = checksum
        )
    }
}
