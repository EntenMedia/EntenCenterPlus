package de.entencenter.core.data.livetv.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import de.entencenter.core.data.livetv.local.dao.ChannelDao
import de.entencenter.core.data.livetv.local.dao.CustomPlaylistDao
import de.entencenter.core.data.livetv.local.dao.ProgramDao
import de.entencenter.core.data.livetv.local.model.ChannelEntity
import de.entencenter.core.data.livetv.local.model.CustomPlaylistEntity
import de.entencenter.core.data.livetv.local.model.ProgramEntity
import de.entencenter.core.data.livetv.local.typeconverters.ChannelTypeConverter
import de.entencenter.core.data.livetv.local.typeconverters.ProgramTypeConverter

@Database(
    entities = [
        ChannelEntity::class,
        ProgramEntity::class,
        CustomPlaylistEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(
    ChannelTypeConverter::class,
    ProgramTypeConverter::class
)
abstract class LiveTvDatabase : RoomDatabase() {

    abstract fun channelDao(): ChannelDao

    abstract fun programDao(): ProgramDao

    abstract fun customPlaylistDao(): CustomPlaylistDao

    companion object {

        @Volatile
        private var INSTANCE: LiveTvDatabase? = null

        fun getInstance(context: Context): LiveTvDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LiveTvDatabase::class.java,
                    "entencenter_livetv.db"
                )
                    .addMigrations(*LiveTvMigrationHelper.MIGRATIONS)
                    .setJournalMode(RoomDatabase.JournalMode.WAL)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun invalidateInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
