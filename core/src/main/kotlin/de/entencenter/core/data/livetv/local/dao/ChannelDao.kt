package de.entencenter.core.data.livetv.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.livetv.local.model.ChannelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {

    @Query("SELECT * FROM channels ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun getAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE provider_id = :providerId ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun getChannelsByProvider(providerId: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE (:group IS NULL OR \"group\" = :group) ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun getChannelsByGroup(group: String?): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE is_hidden = 0 ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun getVisibleChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE is_hidden = 1 ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun getHiddenChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getChannelById(id: Long): ChannelEntity?

    @Query("SELECT * FROM channels WHERE provider_id = :providerId AND channel_id = :channelId LIMIT 1")
    suspend fun getChannelByProviderAndChannelId(providerId: String, channelId: String): ChannelEntity?

    @Query("SELECT * FROM channels WHERE name LIKE :query ESCAPE '\\' ORDER BY position ASC, name COLLATE NOCASE ASC")
    fun searchChannels(query: String): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(channel: ChannelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>): List<Long>

    @Update
    suspend fun update(channel: ChannelEntity): Int

    @Update
    suspend fun updateAll(channels: List<ChannelEntity>): Int

    @Delete
    suspend fun delete(channel: ChannelEntity): Int

    @Delete
    suspend fun deleteAll(channels: List<ChannelEntity>): Int

    @Query("DELETE FROM channels")
    suspend fun deleteAll(): Int

    @Query("DELETE FROM channels WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM channels WHERE provider_id = :providerId")
    suspend fun deleteByProvider(providerId: String): Int

    @Query("UPDATE channels SET position = :position WHERE id = :id")
    suspend fun updatePosition(id: Long, position: Int): Int

    @Query("UPDATE channels SET is_hidden = :hidden WHERE id = :id")
    suspend fun updateHidden(id: Long, hidden: Boolean): Int

    @Query("UPDATE channels SET \"group\" = :group WHERE id = :id")
    suspend fun updateGroup(id: Long, group: String?): Int

    @Query("SELECT MAX(position) FROM channels")
    suspend fun getMaxPosition(): Int?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM channels WHERE is_hidden = 0")
    suspend fun countVisible(): Int

    @Transaction
    suspend fun reorderChannels(orderedIds: List<Long>) {
        val current = loadAllChannelsInternal()
        val byId = current.associateBy { it.id }
        for ((index, id) in orderedIds.withIndex()) {
            val entity = byId[id] ?: continue
            update(entity.copy(position = index))
        }
    }

    @Query("SELECT * FROM channels ORDER BY position ASC, name COLLATE NOCASE ASC")
    private suspend fun loadAllChannelsInternal(): List<ChannelEntity>
}
