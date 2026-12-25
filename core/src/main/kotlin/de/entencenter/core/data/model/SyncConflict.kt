package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class SyncConflict(
    /** Eindeutige Kennung dieses Konflikts. */
    val conflictId: String = UUID.randomUUID().toString(),
    /** ID des NAS, zu dem der Konflikt gehört. */
    val nasId: String,
    /** ID des Profils, zu dem der Konflikt gehört. */
    val profileId: String,
    /** Art der betroffenen Daten (z. B. "rating", "playback", "queue", "catalog"). */
    val dataType: String,
    /** ID des betroffenen Entitäts innerhalb des Datentyps. */
    val entityId: String,
    /** Serialisierter lokaler Stand (JSON oder ähnlich), der den Konflikt ausgelöst hat. */
    val localValue: String?,
    /** Serialisierter remote Stand (JSON oder ähnlich), der im Konflikt steht. */
    val remoteValue: String?,
    /** Zeitstempel des lokalen Standes in Millisekunden seit der Epoche. */
    val localTimestamp: Long,
    /** Zeitstempel des remote Standes in Millisekunden seit der Epoche. */
    val remoteTimestamp: Long,
    /** Zeitpunkt der Konflikt-Erkennung in Millisekunden seit der Epoche. */
    val detectedAt: Long = System.currentTimeMillis(),
    /** Gibt an, ob der Konflikt bereits aufgelöst wurde. */
    val resolved: Boolean = false,
    /** Art der Auflösung: "local_wins", "remote_wins", "merged", "manual" oder null. */
    val resolution: String? = null,
    /** Zeitpunkt der Auflösung in Millisekunden seit der Epoche. */
    val resolvedAt: Long? = null,
    /** Kennung des auflösenden Geräts oder "system"/"user". */
    val resolvedBy: String? = null
) {
    /** Gibt zurück, ob der Konflikt noch offen ist. */
    val isOpen: Boolean get() = !resolved
}
