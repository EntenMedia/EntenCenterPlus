package de.entencenter.core.network.nas

import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

/**
 * Metadaten zu einer Datei oder einem Ordner auf dem NAS.
 */
data class NasFileMetadata(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long?,
    val mimeType: String?,
    val isDirectory: Boolean = false,
    val isReadable: Boolean = true,
    val isWritable: Boolean = false,
    val isHidden: Boolean = false,
    val protocol: NasProtocol,
    val etag: String? = null,
    val contentType: String? = null
)

/**
 * Abstraktion einer Datei auf dem NAS.
 *
 * Implementierungen existieren für SMB, WebDAV, FTP/FTPS, SFTP, UPnP/DLNA und NFS.
 * Alle blockierenden Operationen sind als [suspend] deklariert und müssen im
 * entsprechenden I/O-Dispatcher aufgerufen werden.
 */
interface NasFile : Closeable {

    /** Metadaten der Datei. */
    val metadata: NasFileMetadata

    /** Prüft, ob die Datei noch existiert. */
    suspend fun exists(): NasResult<Boolean>

    /** Gibt die Dateigröße in Bytes zurück. */
    suspend fun length(): NasResult<Long>

    /** Gibt den letzten Änderungszeitpunkt zurück (Millisekunden seit Epoch oder null). */
    suspend fun lastModified(): NasResult<Long?>

    /** Öffnet einen Lesestrom. Der Aufrufer ist für das Schließen verantwortlich. */
    suspend fun openRead(): NasResult<InputStream>

    /** Öffnet einen Schreibstrom. [append] hängt Daten an eine bestehende Datei an. */
    suspend fun openWrite(append: Boolean = false): NasResult<OutputStream>

    /** Liest den gesamten Inhalt als Byte-Array. */
    suspend fun readFully(): NasResult<ByteArray>

    /** Liest maximal [limit] Bytes als Byte-Array. */
    suspend fun readFully(limit: Int): NasResult<ByteArray>

    /** Schreibt den gesamten Inhalt. */
    suspend fun write(data: ByteArray): NasResult<Unit>

    /** Schreibt einen Teil des Inhalts ab [offset] mit der Länge [length]. */
    suspend fun write(data: ByteArray, offset: Int, length: Int): NasResult<Unit>

    /** Kopiert die Datei in einen Zielordner. */
    suspend fun copyTo(destination: NasFolder, newName: String? = null): NasResult<NasFile>

    /** Verschiebt die Datei in einen Zielordner. */
    suspend fun moveTo(destination: NasFolder, newName: String? = null): NasResult<NasFile>

    /** Löscht die Datei. Gibt true zurück, falls erfolgreich. */
    suspend fun delete(): NasResult<Boolean>

    /** Benennt die Datei um. Gibt die umbenannte Datei zurück. */
    suspend fun rename(newName: String): NasResult<NasFile>

    /** Schließt alle zugehörigen Ressourcen. */
    override fun close()

    /**
     * Führt [block] mit einem geöffneten Lesestrom aus und schließt den Strom
     * automatisch danach, auch bei Fehlern.
     */
    suspend fun <T> useRead(block: (InputStream) -> T): NasResult<T> {
        return when (val open = openRead()) {
            is NasResult.Success -> {
                val input = open.data
                return try {
                    NasResult.success(block(input))
                } catch (e: Exception) {
                    NasResult.failure(NasException("Fehler beim Lesen der Datei", e))
                } finally {
                    input.close()
                }
            }
            is NasResult.Failure -> open
        }
    }

    /**
     * Führt [block] mit einem geöffneten Schreibstrom aus und schließt den Strom
     * automatisch danach, auch bei Fehlern.
     */
    suspend fun <T> useWrite(append: Boolean = false, block: (OutputStream) -> T): NasResult<T> {
        return when (val open = openWrite(append)) {
            is NasResult.Success -> {
                val output = open.data
                return try {
                    NasResult.success(block(output))
                } catch (e: Exception) {
                    NasResult.failure(NasException("Fehler beim Schreiben der Datei", e))
                } finally {
                    output.close()
                }
            }
            is NasResult.Failure -> open
        }
    }

    /** Gibt eine Debug-String-Repräsentation zurück. */
    fun toDebugString(): String =
        "NasFile(name=${metadata.name}, path=${metadata.path}, size=${metadata.size}, " +
            "protocol=${metadata.protocol})"
}
