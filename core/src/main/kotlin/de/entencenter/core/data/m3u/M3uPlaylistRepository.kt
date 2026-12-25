package de.entencenter.core.data.m3u

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import de.entencenter.core.data.model.M3uPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@Dao
interface M3uPlaylistDao {

    @Query("SELECT * FROM m3u_playlist ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getAll(): Flow<List<M3uPlaylist>>

    @Query("SELECT * FROM m3u_playlist WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): M3uPlaylist?

    @Query("SELECT * FROM m3u_playlist WHERE isActive = 1 ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getActive(): Flow<List<M3uPlaylist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: M3uPlaylist): Long

    @Update
    suspend fun update(playlist: M3uPlaylist): Int

    @Query("DELETE FROM m3u_playlist WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("UPDATE m3u_playlist SET isActive = :active, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, updatedAt: Long): Int

    @Query("UPDATE m3u_playlist SET lastReloaded = :timestamp, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markReloaded(id: Long, timestamp: Long, updatedAt: Long): Int
}

@Database(entities = [M3uPlaylist::class], version = 1, exportSchema = false)
abstract class M3uPlaylistDatabase : RoomDatabase() {

    abstract fun m3uPlaylistDao(): M3uPlaylistDao

    companion object {

        @Volatile
        private var INSTANCE: M3uPlaylistDatabase? = null

        fun getInstance(context: Context): M3uPlaylistDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    M3uPlaylistDatabase::class.java,
                    "m3u_playlists.db"
                )
                    .setJournalMode(RoomDatabase.JournalMode.WAL)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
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

interface M3uPlaylistRepository {

    fun getAllPlaylists(): Flow<List<M3uPlaylist>>

    fun getActivePlaylists(): Flow<List<M3uPlaylist>>

    suspend fun getPlaylistById(id: Long): M3uPlaylist?

    suspend fun addPlaylist(playlist: M3uPlaylist): Long

    suspend fun updatePlaylist(playlist: M3uPlaylist): Int

    suspend fun deletePlaylist(id: Long): Int

    suspend fun setActive(id: Long, active: Boolean): Int

    suspend fun markReloaded(id: Long): Int

    suspend fun getDueForReload(now: Long): List<M3uPlaylist>

    fun shutdown()
}

class M3uPlaylistRepositoryImpl(private val context: Context) : M3uPlaylistRepository {

    private val db: M3uPlaylistDatabase = M3uPlaylistDatabase.getInstance(context)
    private val dao: M3uPlaylistDao = db.m3uPlaylistDao()

    override fun getAllPlaylists(): Flow<List<M3uPlaylist>> = dao.getAll()

    override fun getActivePlaylists(): Flow<List<M3uPlaylist>> = dao.getActive()

    override suspend fun getPlaylistById(id: Long): M3uPlaylist? = dao.getById(id)

    override suspend fun addPlaylist(playlist: M3uPlaylist): Long = dao.insert(playlist)

    override suspend fun updatePlaylist(playlist: M3uPlaylist): Int = dao.update(playlist)

    override suspend fun deletePlaylist(id: Long): Int = dao.deleteById(id)

    override suspend fun setActive(id: Long, active: Boolean): Int =
        dao.setActive(id, active, System.currentTimeMillis())

    override suspend fun markReloaded(id: Long): Int =
        dao.markReloaded(id, System.currentTimeMillis(), System.currentTimeMillis())

    override suspend fun getDueForReload(now: Long): List<M3uPlaylist> =
        withContext(Dispatchers.Default) {
            dao.getAll().first().filter { playlist ->
                playlist.isActive &&
                    playlist.reloadIntervalMinutes != null &&
                    playlist.lastReloaded != null &&
                    now - playlist.lastReloaded >= TimeUnit.MINUTES.toMillis(playlist.reloadIntervalMinutes)
            }
        }

    override fun shutdown() {
        M3uPlaylistDatabase.invalidateInstance()
    }
}
