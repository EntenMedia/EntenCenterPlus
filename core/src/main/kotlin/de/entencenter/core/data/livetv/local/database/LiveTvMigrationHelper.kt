package de.entencenter.core.data.livetv.local.database

import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.channels.FileChannel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Migrationshilfe für die Live-TV-Room-Datenbank.
 *
 * Alle Änderungen sind abwärtskompatibel: Es werden nur Spalten und Tabellen hinzugefügt,
 * niemals gelöscht oder umbenannt. Vor jeder Schema-Änderung wird automatisch ein Backup
 * der Datenbankdatei (inkl. WAL/SHM) erstellt.
 */
object LiveTvMigrationHelper {

    private const val DATABASE_NAME = "entencenter_livetv.db"
    private const val CURRENT_SCHEMA_VERSION = 3

    /**
     * Alle verfügbaren Room-Migrationen in chronologischer Reihenfolge.
     * Diese Liste kann an [androidx.room.RoomDatabase.Builder.addMigrations] übergeben werden.
     */
    val MIGRATIONS: List<Migration> = listOf(
        Migration_1_2,
        Migration_2_3
    )

    /**
     * Gibt die aktuelle Ziel-Schemaversion zurück.
     */
    fun currentSchemaVersion(): Int = CURRENT_SCHEMA_VERSION

    /**
     * Erstellt ein Zeitstempel-Backup der Live-TV-Datenbank im app-private Backup-Verzeichnis.
     * Gibt die Backup-Datei zurück oder null, wenn noch keine Datenbank existiert.
     */
    fun backupDatabase(context: Context): File? {
        val dbFile = context.databasePath(DATABASE_NAME)
        if (!dbFile.exists()) return null

        val backupDir = File(context.noBackupFilesDir, "livetv_backups").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(Date())
        val backupFile = File(backupDir, "livetv_$timestamp.db")

        copyFile(dbFile, backupFile)

        listOf("-wal", "-shm").forEach { suffix ->
            val source = File(dbFile.absolutePath + suffix)
            if (source.exists()) {
                copyFile(source, File(backupFile.absolutePath + suffix))
            }
        }

        return backupFile
    }

    /**
     * Stellt eine Datenbank aus einer zuvor erstellten Backup-Datei wieder her.
     * Gibt true zurück, wenn die Wiederherstellung erfolgreich war.
     */
    fun restoreDatabase(context: Context, backupFile: File): Boolean {
        if (!backupFile.exists()) return false

        val dbFile = context.databasePath(DATABASE_NAME)
        copyFile(backupFile, dbFile)

        listOf("-wal", "-shm").forEach { suffix ->
            val source = File(backupFile.absolutePath + suffix)
            val target = File(dbFile.absolutePath + suffix)
            if (source.exists()) {
                copyFile(source, target)
            } else {
                target.delete()
            }
        }

        return true
    }

    /**
     * Führt alle notwendigen Migrationen von [fromVersion] auf [toVersion] aus.
     * Vor der Ausführung wird automatisch ein Backup erstellt.
     * Gibt true zurück, wenn mindestens eine Migration angewendet wurde.
     */
    fun migrate(
        context: Context,
        database: SupportSQLiteDatabase,
        fromVersion: Int,
        toVersion: Int
    ): Boolean {
        if (fromVersion >= toVersion) return false

        backupDatabase(context)

        val applicable = MIGRATIONS.filter {
            it.startVersion >= fromVersion && it.endVersion <= toVersion
        }
        applicable.forEach { it.migrate(database) }
        return applicable.isNotEmpty()
    }

    private object Migration_1_2 : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            addColumnIfNotExists(database, "channels", "nas_id", "TEXT DEFAULT ''")
            addColumnIfNotExists(database, "channels", "profile_id", "TEXT DEFAULT ''")
            addColumnIfNotExists(database, "epg_program", "nas_id", "TEXT DEFAULT ''")
            addColumnIfNotExists(database, "epg_program", "profile_id", "TEXT DEFAULT ''")
            addColumnIfNotExists(database, "custom_m3u_playlist", "nas_id", "TEXT DEFAULT ''")
            addColumnIfNotExists(database, "custom_m3u_playlist", "profile_id", "TEXT DEFAULT ''")

            database.execSQL("CREATE INDEX IF NOT EXISTS idx_channel_nas_profile ON channels(nas_id, profile_id)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_program_nas_profile ON epg_program(nas_id, profile_id)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_playlist_nas_profile ON custom_m3u_playlist(nas_id, profile_id)")
        }
    }

    private object Migration_2_3 : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            /*
             * Die zuvor geplante Tabelle live_playback_position wurde entfernt,
             * da sie nicht in den @Database-Entities von LiveTvDatabase deklariert ist.
             * Room verwaltet nur explizit deklarierte Entities. Eine nicht deklarierte
             * Tabelle würde zu Schema-Inkonsistenzen führen.
             *
             * Diese Migration bleibt als Platzhalter bestehen, damit bestehende
             * Datenbanken von Version 2 auf 3 aktualisiert werden können, ohne
             * dass Room einen Migration-Fehler meldet.
             */
        }
    }

    private fun addColumnIfNotExists(
        database: SupportSQLiteDatabase,
        table: String,
        column: String,
        definition: String
    ) {
        if (column in getColumnNames(database, table)) return
        database.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
    }

    private fun getColumnNames(database: SupportSQLiteDatabase, table: String): Set<String> {
        val cursor = database.query("PRAGMA table_info($table)")
        val names = mutableSetOf<String>()
        try {
            while (cursor.moveToNext()) {
                val name = cursor.getString(1)
                if (name != null) names.add(name)
            }
        } finally {
            cursor.close()
        }
        return names
    }

    private fun copyFile(source: File, dest: File) {
        FileInputStream(source).use { input ->
            FileOutputStream(dest).use { output ->
                val inputChannel = input.channel
                val outputChannel = output.channel
                inputChannel.transferTo(0, inputChannel.size(), outputChannel)
            }
        }
    }
}
