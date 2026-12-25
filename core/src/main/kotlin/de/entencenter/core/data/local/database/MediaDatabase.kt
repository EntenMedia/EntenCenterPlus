package de.entencenter.core.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import de.entencenter.core.data.local.dao.CachedMediaItemDao
import de.entencenter.core.data.local.dao.PlaybackPositionDao
import de.entencenter.core.data.local.dao.PlayQueueDao
import de.entencenter.core.data.local.dao.SyncMetadataDao
import de.entencenter.core.data.local.database.typeconverters.MediaTypeConverters
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.model.PlaybackPosition
import de.entencenter.core.data.model.PlayQueueEntry
import de.entencenter.core.data.model.SyncMetadata
import de.entencenter.core.data.model.UserRating

@Database(
    entities = [
        CachedMediaItem::class,
        UserRating::class,
        PlayQueueEntry::class,
        PlaybackPosition::class,
        SyncMetadata::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MediaTypeConverters::class)
abstract class MediaDatabase : RoomDatabase() {

    abstract fun cachedMediaItemDao(): CachedMediaItemDao

    abstract fun userRatingDao(): UserRatingDao

    abstract fun playQueueDao(): PlayQueueDao

    abstract fun playbackPositionDao(): PlaybackPositionDao

    abstract fun syncMetadataDao(): SyncMetadataDao

    companion object {

        @Volatile
        private var INSTANCE: MediaDatabase? = null

        fun getInstance(context: Context): MediaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MediaDatabase::class.java,
                    "entencenter_media.db"
                )
                    .addMigrations(*MigrationHelper.ALL_MIGRATIONS)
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
