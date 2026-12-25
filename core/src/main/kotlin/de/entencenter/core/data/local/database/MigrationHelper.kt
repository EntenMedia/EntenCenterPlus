package de.entencenter.core.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.room.Migration
import androidx.room.SupportSQLiteDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MigrationHelper {

    private const val TAG = "MigrationHelper"
    private const val BACKUP_FOLDER_NAME = "entencenter_db_backups"

    /**
     * Alle Room-Migrationen für [MediaDatabase], aufsteigend nach [Migration.startVersion] sortiert.
     * MediaDatabase befindet sich aktuell bei Schema-Version 1, daher ist die Liste noch leer.
     * Zukünftige Migrationen (z. B. 1 -> 2) werden hier als [Migration]-Instanzen ergänzt.
     */
    val ALL_MIGRATIONS: Array<Migration>
        get() = emptyArray()

    /**
     * Erstellt vor einer Datenbankänderung ein Zeitstempel-Backup der angegebenen Room-Datenbank.
     * Es wird ein WAL-Checkpoint über die übergebene [SupportSQLiteDatabase]-Instanz erzwungen,
     * damit die Kopie konsistent ist. Es wird keine zweite Datenbankverbindung geöffnet.
     * Gibt die Backup-Datei zurück oder null, wenn keine Quelldatei existiert.
     */
    fun backupDatabaseBeforeMigration(
        database: SupportSQLiteDatabase,
        context: Context,
        databaseName: String
    ): File? {
        val sourceFile = context.getDatabasePath(databaseName)
        if (!sourceFile.exists()) {
            return null
        }

        val backupDir = File(context.noBackupFilesDir, BACKUP_FOLDER_NAME)
        if (!backupDir.exists() && !backupDir.mkdirs()) {
            return null
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.getDefault()).format(Date())
        val backupFile = File(backupDir, "$databaseName.$timestamp.bak")

        checkpointWal(database)

        return copyFile(sourceFile, backupFile)
    }

    /**
     * Führt einen WAL-Checkpoint (TRUNCATE) über die bestehende Room-Datenbankverbindung durch,
     * damit alle ausstehenden Schreibvorgänge in die Hauptdatenbankdatei zurückgeschrieben werden.
     * Dies ist notwendig für konsistente Backups im WAL-Modus.
     */
    private fun checkpointWal(database: SupportSQLiteDatabase) {
        try {
            database.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
        } catch (e: Exception) {
            Log.e(TAG, "WAL-Checkpoint über Room-Verbindung fehlgeschlagen", e)
        }
    }

    private fun copyFile(source: File, destination: File): File {
        FileInputStream(source).use { input ->
            FileOutputStream(destination).use { output ->
                val sourceChannel = input.channel
                val destinationChannel = output.channel
                sourceChannel.transferTo(0, sourceChannel.size(), destinationChannel)
            }
        }
        return destination
    }

    /**
     * Liefert die aktuelle Benutzerversion (PRAGMA user_version) einer Room-Datenbankdatei.
     * Gibt 0 zurück, wenn die Datei nicht existiert oder nicht gelesen werden kann.
     */
    fun getDatabaseVersion(context: Context, databaseName: String): Int {
        val dbFile = context.getDatabasePath(databaseName)
        if (!dbFile.exists()) return 0

        return try {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val cursor = db.rawQuery("PRAGMA user_version", null)
                try {
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                } finally {
                    cursor.close()
                }
            }
        } catch (e: Exception) {
            0
        }
    }

    /**
     * Prüft, ob eine Migration von [currentVersion] auf [targetVersion] erforderlich ist.
     */
    fun isMigrationRequired(currentVersion: Int, targetVersion: Int): Boolean =
        currentVersion > 0 && currentVersion < targetVersion

    /**
     * Filtert alle Migrationen aus [allMigrations], die für den Versionssprung von
     * [fromVersion] auf [toVersion] benötigt werden, und gibt sie aufsteigend sortiert zurück.
     */
    fun migrationsForRange(
        fromVersion: Int,
        toVersion: Int,
        allMigrations: Array<Migration>
    ): List<Migration> {
        return allMigrations
            .filter { migration ->
                migration.startVersion >= fromVersion && migration.endVersion <= toVersion
            }
            .sortedBy { it.startVersion }
    }

    /**
     * Abstrakte Basisklasse für konkrete Room-Schema-Migrationen.
     * Wird erst hinzugefügt, wenn MediaDatabase die Versionsnummer erhöht.
     */
    abstract class SchemaMigration(startVersion: Int, endVersion: Int) : Migration(startVersion, endVersion) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Überschreiben in konkreten Unterklassen.
        }
    }
}
