package de.entencenter.core.network.nas.wal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong

/**
 * Typ der WAL-Operation.
 */
@Serializable
enum class WalOperationType {
    @SerialName("CREATE") CREATE,
    @SerialName("UPDATE") UPDATE,
    @SerialName("DELETE") DELETE,
    @SerialName("SCHEMA_MIGRATION") SCHEMA_MIGRATION,
    @SerialName("BACKUP") BACKUP,
    @SerialName("RESTORE") RESTORE
}

/**
 * Status eines WAL-Eintrags.
 */
@Serializable
enum class WalEntryStatus {
    @SerialName("PENDING") PENDING,
    @SerialName("APPLIED") APPLIED,
    @SerialName("FAILED") FAILED,
    @SerialName("ROLLED_BACK") ROLLED_BACK
}

/**
 * Ein einzelner Eintrag im Schreibprotokoll (Write-Ahead Log) im NAS-Ordner `wal/`.
 * Dient der konsistenten Koordination gleichzeitiger Zugriffe mehrerer Geräte auf
 * dieselben NAS-Daten und Dateien.
 */
@Serializable
data class WalEntry(
    /** Eindeutige Kennung des Eintrags. */
    val id: String = UUID.randomUUID().toString(),
    /** Log Sequence Number – monoton steigend pro NAS. */
    val lsn: Long,
    /** Erstellungszeitpunkt als Unix-Epoch-Millisekunden. */
    val timestamp: Long = System.currentTimeMillis(),
    /** ID des Geräts, das den Eintrag erstellt hat. */
    val deviceId: String,
    /** ID des Ziel-NAS. */
    val nasId: String,
    /** Art der durchgeführten oder geplanten Operation. */
    val operation: WalOperationType,
    /** Zielpfad auf dem NAS (relativ zum NAS-Root). */
    val path: String,
    /** Optionaler Payload-Inhalt (z. B. JSON-Daten oder Dateiinhalt). */
    val payload: ByteArray? = null,
    /** SHA-256-Prüfsumme des Payloads zur Integritätsprüfung. */
    val payloadHash: String? = null,
    /** Aktueller Verarbeitungsstatus. */
    val status: WalEntryStatus = WalEntryStatus.PENDING,
    /** Zeitpunkt der Anwendung als Unix-Epoch-Millisekunden. */
    val appliedAt: Long? = null,
    /** Fehlermeldung bei fehlgeschlagener Anwendung. */
    val errorMessage: String? = null,
    /** Anzahl der bereits durchgeführten Wiederholungsversuche. */
    val retryCount: Int = 0,
    /** Optionaler Verweis auf ein Backup (z. B. vor Schema-Änderungen). */
    val backupReference: String? = null
) {

    /** Gibt zurück, ob der Eintrag noch verarbeitet werden muss. */
    fun isPending(): Boolean = status == WalEntryStatus.PENDING

    /** Gibt zurück, ob der Eintrag erfolgreich angewendet wurde. */
    fun isApplied(): Boolean = status == WalEntryStatus.APPLIED

    /** Gibt zurück, ob der Eintrag in einem terminalen Status ist (angewendet, fehlgeschlagen oder zurückgerollt). */
    fun isTerminal(): Boolean =
        status == WalEntryStatus.APPLIED ||
        status == WalEntryStatus.FAILED ||
        status == WalEntryStatus.ROLLED_BACK

    /** Berechnet die SHA-256-Prüfsumme des aktuellen Payloads. */
    fun computePayloadHash(): String? {
        return if (payload == null) null else sha256(payload)
    }

    /** Prüft, ob der gespeicherte payloadHash mit dem aktuellen Payload übereinstimmt. */
    fun validatePayloadHash(): Boolean {
        if (payload == null && payloadHash == null) return true
        if (payload == null || payloadHash == null) return false
        return computePayloadHash() == payloadHash
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || other !is WalEntry) return false
        if (id != other.id) return false
        if (lsn != other.lsn) return false
        if (timestamp != other.timestamp) return false
        if (deviceId != other.deviceId) return false
        if (nasId != other.nasId) return false
        if (operation != other.operation) return false
        if (path != other.path) return false
        if (payload != null) {
            if (other.payload == null || !payload.contentEquals(other.payload)) return false
        } else if (other.payload != null) return false
        if (payloadHash != other.payloadHash) return false
        if (status != other.status) return false
        if (appliedAt != other.appliedAt) return false
        if (errorMessage != other.errorMessage) return false
        if (retryCount != other.retryCount) return false
        if (backupReference != other.backupReference) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + lsn.hashCode()
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + deviceId.hashCode()
        result = 31 * result + nasId.hashCode()
        result = 31 * result + operation.hashCode()
        result = 31 * result + path.hashCode()
        result = 31 * result + (if (payload == null) 0 else payload.contentHashCode())
        result = 31 * result + (payloadHash?.hashCode() ?: 0)
        result = 31 * result + status.hashCode()
        result = 31 * result + (appliedAt?.hashCode() ?: 0)
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + retryCount.hashCode()
        result = 31 * result + (backupReference?.hashCode() ?: 0)
        return result
    }

    companion object {
        /** Erstellt einen neuen PENDING-Eintrag für eine Dateioperation. */
        fun create(
            lsn: Long,
            deviceId: String,
            nasId: String,
            operation: WalOperationType,
            path: String,
            payload: ByteArray? = null
        ): WalEntry {
            return WalEntry(
                lsn = lsn,
                deviceId = deviceId,
                nasId = nasId,
                operation = operation,
                path = path,
                payload = payload,
                payloadHash = if (payload == null) null else sha256(payload),
                status = WalEntryStatus.PENDING
            )
        }

        private fun sha256(data: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(data)
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

/**
 * Verwaltet das Write-Ahead Log für ein NAS. Alle Einträge werden thread-sicher
 * in einem internen Puffer gehalten und können sequenziell verarbeitet werden.
 * Die Persistierung erfolgt durch den Aufrufer (z. B. [WalManager]) auf Basis
 * dieser Datenmodelle.
 */
class WriteAheadLog(private val nasId: String, private val deviceId: String) {

    private val entries = ConcurrentLinkedQueue<WalEntry>()
    private val lastLsn = AtomicLong(0L)

    /**
     * Fügt einen neuen PENDING-Eintrag hinzu und gibt ihn mit zugewiesener LSN zurück.
     */
    fun append(
        operation: WalOperationType,
        path: String,
        payload: ByteArray? = null
    ): WalEntry {
        val lsn = lastLsn.incrementAndGet()
        val entry = WalEntry.create(
            lsn = lsn,
            deviceId = deviceId,
            nasId = nasId,
            operation = operation,
            path = path,
            payload = payload
        )
        entries.add(entry)
        return entry
    }

    /**
     * Gibt alle noch nicht verarbeiteten (PENDING) Einträge in LSN-Reihenfolge zurück.
     */
    fun getPendingEntries(): List<WalEntry> =
        entries.filter { it.isPending() }.sortedBy { it.lsn }

    /**
     * Gibt den Eintrag zur angegebenen LSN zurück, falls vorhanden.
     */
    fun findEntry(lsn: Long): WalEntry? =
        entries.firstOrNull { it.lsn == lsn }

    /**
     * Markiert den Eintrag zur angegebenen LSN als angewendet.
     */
    fun markApplied(lsn: Long): Boolean {
        val entry = findEntry(lsn) ?: return false
        return replaceEntry(entry.copy(
            status = WalEntryStatus.APPLIED,
            appliedAt = System.currentTimeMillis()
        ))
    }

    /**
     * Markiert den Eintrag zur angegebenen LSN als fehlgeschlagen.
     */
    fun markFailed(lsn: Long, errorMessage: String): Boolean {
        val entry = findEntry(lsn) ?: return false
        return replaceEntry(entry.copy(
            status = WalEntryStatus.FAILED,
            errorMessage = errorMessage,
            retryCount = entry.retryCount + 1
        ))
    }

    /**
     * Markiert den Eintrag zur angegebenen LSN als zurückgerollt.
     */
    fun markRolledBack(lsn: Long): Boolean {
        val entry = findEntry(lsn) ?: return false
        return replaceEntry(entry.copy(status = WalEntryStatus.ROLLED_BACK))
    }

    /**
     * Gibt die Anzahl der PENDING-Einträge zurück.
     */
    fun pendingCount(): Int = entries.count { it.isPending() }

    /**
     * Gibt die höchste bisher vergebene LSN zurück.
     */
    fun maxLsn(): Long = lastLsn.get()

    /**
     * Entfernt alle terminalen Einträge aus dem lokalen Puffer (Compaction).
     * Gibt die Anzahl der entfernten Einträge zurück.
     */
    fun compact(): Int {
        var removed = 0
        entries.removeIf {
            if (it.isTerminal()) {
                removed++
                true
            } else {
                false
            }
        }
        return removed
    }

    private fun replaceEntry(updated: WalEntry): Boolean {
        val removed = entries.removeIf { it.lsn == updated.lsn }
        if (removed) {
            entries.add(updated)
            return true
        }
        return false
    }
}
