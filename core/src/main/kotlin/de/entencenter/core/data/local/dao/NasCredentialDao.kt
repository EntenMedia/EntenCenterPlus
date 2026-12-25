package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.NasCredential
import kotlinx.coroutines.flow.Flow

@Dao
interface NasCredentialDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(credential: NasCredential): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(credentials: List<NasCredential>): List<Long>

    @Update
    suspend fun update(credential: NasCredential): Int

    @Delete
    suspend fun delete(credential: NasCredential): Int

    @Query("DELETE FROM NasCredential WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM NasCredential WHERE userId = :userId AND nasId = :nasId")
    suspend fun deleteByUserAndNas(userId: String, nasId: String): Int

    @Query("SELECT * FROM NasCredential WHERE id = :id")
    suspend fun findById(id: Long): NasCredential?

    @Query("SELECT * FROM NasCredential WHERE userId = :userId AND nasId = :nasId")
    suspend fun findByUserAndNas(userId: String, nasId: String): NasCredential?

    @Query("SELECT * FROM NasCredential WHERE userId = :userId ORDER BY updatedAt DESC")
    fun findAllByUser(userId: String): Flow<List<NasCredential>>

    @Query("SELECT * FROM NasCredential WHERE nasId = :nasId ORDER BY updatedAt DESC")
    fun findAllByNas(nasId: String): Flow<List<NasCredential>>

    @Query("SELECT * FROM NasCredential ORDER BY updatedAt DESC")
    fun findAll(): Flow<List<NasCredential>>

    @Query("SELECT COUNT(*) FROM NasCredential WHERE userId = :userId AND nasId = :nasId")
    suspend fun existsForUserAndNas(userId: String, nasId: String): Boolean
}
