package de.entencenter.core.network.nas.wal

import de.entencenter.core.network.nas.NasFile
import de.entencenter.core.network.nas.NasFolder
import android.util.Base64
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID

class WalManager @Inject constructor(private val walFolder: NasFolder) {

    private val mutex = Mutex()

    companion object {
        private const val LOG_FILE = "wal.log"
        private const val BACKUP_DIR = "backups"

        fun create(walFolder: NasFolder): WalManager = WalManager(walFolder)
    }

    suspend fun writeEntry(
        operation: WalOperationType,
        target: String,
        payload: String? = null
    ): WalEntry = withContext(Dispatchers.IO) {
        mutex.withLock {
            val id = UUID.randomUUID().toString()
            val timestamp = System.currentTimeMillis()
            val checksum = calculateChecksum(id, timestamp, operation, target, payload)
            val entry = WalEntry(id, timestamp, operation, target, payload, checksum, WalEntryStatus.PENDING)

            val existing = readAllEntriesInternal()
            writeAllEntries(existing + entry)

            return@withLock entry
        }
    }

    suspend fun logWrite(target: String, payload: String?): WalEntry =
        writeEntry(WalOperationType.FILE_WRITE, target, payload)

    suspend fun logCreateFolder(target: String): WalEntry =
        writeEntry(WalOperationType.FOLDER_CREATE, target)

    suspend fun logDelete(target: String): WalEntry =
        writeEntry(WalOperationType.FILE_DELETE, target)

    suspend fun readAllEntries(): List<WalEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            return@withLock readAllEntriesInternal()
        }
    }

    private suspend fun readAllEntriesInternal(): List<WalEntry> {
        val logFile = walFolder.getFile(LOG_FILE) ?: return emptyList()
        val inputStream = logFile.inputStream() ?: return emptyList()

        return inputStream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
            reader.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { deserializeEntry(it) }
                .toList()
        }
    }

    suspend fun readPendingEntries(): List<WalEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            return@withLock readAllEntriesInternal().filter { it.status == WalEntryStatus.PENDING }
        }
    }

    suspend fun applyPendingEntries(): WalResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            val pending = readPendingEntriesInternal()
            if (pending.isEmpty()) return@withLock WalResult.Empty

            val applied = mutableListOf<WalEntry>()
            for (entry in pending) {
                try {
                    validateEntry(entry)
                    executeEntry(entry)
                    val updated = entry.copy(status = WalEntryStatus.APPLIED)
                    replaceEntryInternal(entry, updated)
                    applied.add(updated)
                } catch (e: Throwable) {
                    val failed = entry.copy(status = WalEntryStatus.FAILED)
                    replaceEntryInternal(entry, failed)
                    return@withLock WalResult.Error(e, failed)
                }
            }
            return@withLock WalResult.Success(applied)
        }
    }

    private suspend fun readPendingEntriesInternal(): List<WalEntry> =
        readAllEntriesInternal().filter { it.status == WalEntryStatus.PENDING }

    private suspend fun executeEntry(entry: WalEntry) {
        when (entry.operation) {
            WalOperationType.FILE_WRITE -> {
                val file = walFolder.getFile(entry.target) ?: walFolder.createFile(entry.target)
                val outputStream: OutputStream = file.outputStream()
                    ?: throw IllegalStateException("Ausgabestream für ${entry.target} konnte nicht geöffnet werden")
                outputStream.use { out ->
                    val data = entry.payload?.let {
                        Base64.decode(it, Base64.DEFAULT)
                    } ?: ByteArray(0)
                    out.write(data)
                    out.flush()
                }
            }
            WalOperationType.FILE_DELETE -> {
                walFolder.getFile(entry.target)?.delete()
            }
            WalOperationType.FOLDER_CREATE -> {
                walFolder.getFolder(entry.target) ?: walFolder.createFolder(entry.target)
            }
            WalOperationType.SCHEMA_MIGRATION,
            WalOperationType.DATA_UPDATE,
            WalOperationType.BACKUP -> {
                // Keine unmittelbare Dateioperation erforderlich.
            }
        }
    }

    suspend fun backupBeforeSchemaChange(target: String): NasFile? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val source = walFolder.getFile(target) ?: return@withLock null
            val input = source.inputStream() ?: return@withLock null

            val backupFolder = walFolder.getFolder(BACKUP_DIR) ?: walFolder.createFolder(BACKUP_DIR)
            val timestamp = System.currentTimeMillis()
            val backupName = "${source.name}.$timestamp.bak"
            val backupFile = backupFolder.createFile(backupName)

            input.use { inStream ->
                val output = backupFile.outputStream()
                    ?: throw IllegalStateException("Backup-Datei konnte nicht erstellt werden")
                output.use { outStream ->
                    inStream.copyTo(outStream, 8192)
                    outStream.flush()
                }
            }

            return@withLock backupFile
        }
    }

    suspend fun rollbackEntry(entry: WalEntry): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = entry.copy(status = WalEntryStatus.ROLLED_BACK)
            return@withLock replaceEntryInternal(entry, updated) != null
        }
    }

    suspend fun compact(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val entries = readAllEntriesInternal()
            val remaining = entries.filter { it.status != WalEntryStatus.APPLIED }
            if (remaining.size == entries.size) return@withLock false

            writeAllEntries(remaining)
            return@withLock true
        }
    }

    private fun validateEntry(entry: WalEntry) {
        if (entry.checksum != calculateChecksum(entry.id, entry.timestamp, entry.operation, entry.target, entry.payload)) {
            throw IllegalStateException("WAL-Checksumme stimmt nicht für Eintrag ${entry.id}")
        }
    }

    private suspend fun replaceEntryInternal(old: WalEntry, updated: WalEntry): WalEntry? {
        val entries = readAllEntriesInternal()
        val index = entries.indexOfFirst { it.id == old.id }
        if (index < 0) return null
        val updatedList = entries.toMutableList()
        updatedList[index] = updated
        writeAllEntries(updatedList)
        return updated
    }

    private suspend fun writeAllEntries(entries: List<WalEntry>) {
        val logFile = walFolder.getFile(LOG_FILE) ?: walFolder.createFile(LOG_FILE)
        val outputStream: OutputStream = logFile.outputStream()
            ?: throw IllegalStateException("WAL-Logdatei konnte nicht zum Schreiben geöffnet werden")

        outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            for (entry in entries) {
                writer.write(serializeEntry(entry))
                writer.newLine()
            }
            writer.flush()
        }
    }

    private fun calculateChecksum(
        id: String,
        timestamp: Long,
        operation: WalOperationType,
        target: String,
        payload: String?
    ): String {
        val input = "$id|$timestamp|$operation|$target|$payload"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun serializeEntry(entry: WalEntry): String {
        val payloadEncoded = entry.payload?.let {
            Base64.encodeToString(it.toByteArray(StandardCharsets.UTF_8), Base64.DEFAULT)
        } ?: ""
        return listOf(
            entry.id,
            entry.timestamp.toString(),
            entry.operation.name,
            entry.target,
            payloadEncoded,
            entry.checksum,
            entry.status.name
        ).joinToString("\t")
    }

    private fun deserializeEntry(line: String): WalEntry? {
        return try {
            val parts = line.split("\t")
            if (parts.size != 7) return null
            val id = parts[0]
            val timestamp = parts[1].toLong()
            val operation = WalOperationType.valueOf(parts[2])
            val target = parts[3]
            val payload = if (parts[4].isNotEmpty()) parts[4] else null
            val checksum = parts[5]
            val status = WalEntryStatus.valueOf(parts[6])
            WalEntry(id, timestamp, operation, target, payload, checksum, status)
        } catch (e: Exception) {
            null
        }
    }
}
