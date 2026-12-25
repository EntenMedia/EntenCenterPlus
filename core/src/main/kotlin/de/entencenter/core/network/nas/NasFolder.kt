package de.entencenter.core.network.nas

import kotlinx.coroutines.flow.Flow

/**
 * Abstraktion eines Ordners auf dem NAS.
 *
 * Bietet protokollunabhängige Operationen zum Auflisten, Erstellen, Löschen
 * und zur Existenzprüfung von Verzeichnissen auf dem NAS.
 */
interface NasFolder {

    /** Der Name des Ordners (ohne übergeordneten Pfad). */
    val name: String

    /** Der vollständige Pfad des Ordners auf dem NAS. */
    val path: String

    /** Zeitpunkt der letzten Änderung in Millisekunden seit der Epoche, falls bekannt. */
    val lastModified: Long?

    /**
     * Prüft, ob der Ordner auf dem NAS existiert.
     *
     * @return [NasResult] mit [Boolean] `true` wenn der Ordner existiert, andernfalls `false`.
     *         Im Fehlerfall enthält das Ergebnis eine [NasException].
     */
    suspend fun exists(): NasResult<Boolean>

    /**
     * Erstellt den Ordner auf dem NAS, einschließlich aller notwendigen übergeordneten
     * Verzeichnisse, sofern das Protokoll dies unterstützt.
     *
     * @return [NasResult] mit [Unit] bei Erfolg, andernfalls eine [NasException].
     */
    suspend fun create(): NasResult<Unit>

    /**
     * Löscht den Ordner auf dem NAS.
     *
     * @return [NasResult] mit [Unit] bei Erfolg, andernfalls eine [NasException].
     *         Schlägt fehl, wenn der Ordner nicht leer ist und das Protokoll dies nicht zulässt.
     */
    suspend fun delete(): NasResult<Unit>

    /**
     * Listet den Inhalt des Ordners auf.
     *
     * @return [NasResult] mit einer Liste von [NasFile] Objekten, die Dateien und
     *         Unterordner repräsentieren. Im Fehlerfall enthält das Ergebnis eine [NasException].
     */
    suspend fun list(): NasResult<List<NasFile>>

    /**
     * Listet den Inhalt des Ordners als [Flow] von [NasFile] Einträgen auf.
     * Eignet sich für große Verzeichnisse, da Einträge schrittweise geliefert werden können.
     *
     * @return Ein [Flow], der [NasFile] Einträge emittiert und mit Abschluss endet.
     *         Fehler werden als [NasException] im Flow emittiert.
     */
    fun listFlow(): Flow<NasFile>
}
