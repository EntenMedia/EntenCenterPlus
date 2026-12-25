package de.entencenter.core.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.SupportSQLiteDatabase
import androidx.room.migration.Migration
import androidx.room.TypeConverters
import de.entencenter.core.BuildConfig
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.local.dao.UserProfileDao
import de.entencenter.core.data.local.database.typeconverters.FskRatingTypeConverter
import de.entencenter.core.data.local.database.typeconverters.NasCredentialTypeConverter
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.security.CryptoUtils

@Database(
    entities = [UserProfile::class, NasCredential::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(
    FskRatingTypeConverter::class
)
abstract class SecurityDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun nasCredentialDao(): NasCredentialDao

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Keine destruktiven Änderungen. Zukünftige Schema-Anpassungen
            // hier schrittweise ergänzen, ohne bestehende Daten zu löschen.
        }
    }

    companion object {
        @Volatile private var INSTANCE: SecurityDatabase? = null

        fun getDatabase(context: Context): SecurityDatabase {
            return INSTANCE ?: synchronized(this) {
                val applicationContext = context.applicationContext
                val cryptoUtils = CryptoUtils(applicationContext)
                val nasCredentialTypeConverter = NasCredentialTypeConverter(cryptoUtils)
                val builder = Room.databaseBuilder(
                    applicationContext,
                    SecurityDatabase::class.java,
                    "entencenter_security.db"
                )
                .setJournalMode(RoomDatabase.JournalMode.WAL)
                .addMigrations(MIGRATION_1_2)
                .addTypeConverter(nasCredentialTypeConverter)

                if (BuildConfig.DEBUG) {
                    builder.fallbackToDestructiveMigration()
                }

                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }
    }
}
