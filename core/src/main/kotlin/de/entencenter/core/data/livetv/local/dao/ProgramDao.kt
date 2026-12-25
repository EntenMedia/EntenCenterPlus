package de.entencenter.core.data.livetv.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.livetv.local.model.ProgramEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {

    @Query("SELECT * FROM epg_program ORDER BY start_time ASC, id ASC")
    fun getAll(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM epg_program WHERE channel_id = :channelId ORDER BY start_time ASC, id ASC")
    fun getByChannelId(channelId: String): Flow<List<ProgramEntity>>

    @Query("""
        SELECT * FROM epg_program
        WHERE channel_id = :channelId
          AND start_time <= :now
          AND end_time > :now
        ORDER BY start_time DESC
        LIMIT 1
    """)
    fun getCurrentProgram(channelId: String, now: Long): Flow<ProgramEntity?>

    @Query("""
        SELECT * FROM epg_program
        WHERE channel_id = :channelId
          AND start_time >= :after
        ORDER BY start_time ASC, id ASC
        LIMIT :limit
    """)
    fun getUpcomingPrograms(channelId: String, after: Long, limit: Int): Flow<List<ProgramEntity>>

    @Query("""
        SELECT * FROM epg_program
        WHERE channel_id = :channelId
          AND start_time >= :startTime
          AND start_time < :endTime
        ORDER BY start_time ASC, id ASC
    """)
    fun getProgramsInTimeRange(
        channelId: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM epg_program WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProgramEntity?

    @Query("""
        SELECT * FROM epg_program
        WHERE channel_id = :channelId
          AND end_time <= :now
        ORDER BY end_time DESC, id DESC
    """)
    fun getHistoryForChannel(channelId: String, now: Long): Flow<List<ProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(program: ProgramEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<ProgramEntity>): List<Long>

    @Update
    suspend fun update(program: ProgramEntity): Int

    @Delete
    suspend fun delete(program: ProgramEntity): Int

    @Query("DELETE FROM epg_program WHERE channel_id = :channelId")
    suspend fun deleteByChannelId(channelId: String): Int

    @Query("DELETE FROM epg_program")
    suspend fun deleteAll(): Int

    @Query("DELETE FROM epg_program WHERE end_time < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long): Int

    @Transaction
    suspend fun refreshPrograms(channelId: String, programs: List<ProgramEntity>) {
        deleteByChannelId(channelId)
        insertAll(programs)
    }
}
