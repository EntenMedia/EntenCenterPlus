package de.entencenter.core.network.nas

import de.entencenter.core.network.nas.wal.WriteAheadLog

/**
 * Interface für eine NAS-Verbindung.
 *
 * Eine Verbindung repräsentiert eine authentifizierte Sitzung zu einem NAS über ein bestimmtes
 * Protokoll (SMB, WebDAV, FTP, SFTP, …). Sie verwaltet das Öffnen, Schließen, die
 * Erreichbarkeitsprüfung und das Sitzungslimit für gleichzeitige Mehrgeräte-Zugriffe.
 */
interface NasConnection {

    /** Das entdeckte NAS-Gerät, mit dem verbunden wird. */
    val device: NasDevice

    /** Die Konfiguration für dieses NAS (Adressen, Protokolle, Pufferverhalten, …). */
    val config: NasConfig

    /** Gibt zurück, ob die Verbindung derzeit geöffnet ist. */
    val isOpen: Boolean

    /** Maximale Anzahl gleichzeitiger Sitzungen für dieses NAS (0 = unbegrenzt). */
    val sessionLimit: Int

    /** Aktuelle Anzahl offener Sitzungen dieser Verbindung. */
    val currentSessionCount: Int

    /**
     * Öffnet die Verbindung und authentifiziert sich am NAS.
     *
     * @return Erfolg oder [NasException] mit passendem Fehlercode.
     */
    suspend fun open(): NasResult<Unit>

    /**
     * Schließt die Verbindung und gibt alle Ressourcen frei.
     */
    suspend fun close(): NasResult<Unit>

    /**
     * Prüft, ob das NAS über das konfigurierte Protokoll erreichbar ist.
     */
    suspend fun isReachable(): NasResult<Boolean>

    /**
     * Prüft, ob eine weitere Sitzung geöffnet werden darf, ohne das Sitzungslimit zu überschreiten.
     */
    suspend fun checkSessionLimit(): NasResult<Boolean>

    /**
     * Erhöht den Sitzungszähler um eins. Muss vor einer neuen Arbeits-Sitzung aufgerufen werden.
     */
    suspend fun acquireSession(): NasResult<Unit>

    /**
     * Verringert den Sitzungszähler um eins. Muss nach Abschluss einer Arbeits-Sitzung aufgerufen werden.
     */
    suspend fun releaseSession(): NasResult<Unit>

    /**
     * Führt einen detaillierten Gesundheitscheck durch (Erreichbarkeit, Anmeldung, Lese-/Schreibrechte).
     */
    suspend fun healthCheck(): NasResult<NasHealth>

    // --- Datei- und Ordnerzugriff ---

    /**
     * Gibt den Stammordner des konfigurierten NAS-Root zurück.
     */
    suspend fun getRootFolder(): NasResult<NasFolder>

    /**
     * Gibt den Ordner für den angegebenen Pfad zurück.
     */
    suspend fun getFolder(path: String): NasResult<NasFolder>

    /**
     * Gibt die Datei für den angegebenen Pfad zurück.
     */
    suspend fun getFile(path: String): NasResult<NasFile>

    /**
     * Erstellt einen Ordner am angegebenen Pfad.
     */
    suspend fun createFolder(path: String): NasResult<NasFolder>

    /**
     * Löscht eine Datei oder einen Ordner.
     *
     * @param recursive Wenn true und es sich um einen Ordner handelt, wird dieser rekursiv gelöscht.
     */
    suspend fun delete(path: String, recursive: Boolean): NasResult<Boolean>

    // --- Write-Ahead-Log (WAL) für konsistente Mehrgeräte-Zugriffe ---

    /**
     * Schreibt einen WAL-Eintrag auf das NAS (Ordner wal/).
     */
    suspend fun writeWalEntry(entry: WriteAheadLog.Entry): NasResult<Unit>

    /**
     * Liest alle ausstehenden WAL-Einträge vom NAS.
     */
    suspend fun readWalEntries(): NasResult<List<WriteAheadLog.Entry>>

    /**
     * Wendet ausstehende WAL-Einträge an und löscht sie danach.
     */
    suspend fun applyWal(): NasResult<Unit>

    /**
     * Löscht den WAL ohne Anwendung (z. B. bei Rücksetzen).
     */
    suspend fun clearWal(): NasResult<Unit>
}

/**
 * Ergebnis eines detaillierten Gesundheitschecks.
 */
data class NasHealth(
    val reachable: Boolean,
    val authenticated: Boolean,
    val readAccess: Boolean,
    val writeAccess: Boolean,
    val latencyMs: Long,
    val protocol: String,
    val message: String = ""
) {
    val isHealthy: Boolean
        get() = reachable && authenticated && readAccess && writeAccess
}
