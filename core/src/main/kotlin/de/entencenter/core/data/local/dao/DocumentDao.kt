package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.model.DocumentItem
import de.entencenter.core.data.model.DocumentPage
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    // --- DocumentItem ---

    @Query("SELECT * FROM document_item WHERE id = :documentId LIMIT 1")
    suspend fun getDocumentById(documentId: String): DocumentItem?

    @Query("SELECT * FROM document_item WHERE nasId = :nasId AND profileId = :profileId ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getDocumentsByNasAndProfile(nasId: String, profileId: String): Flow<List<DocumentItem>>

    @Query("SELECT * FROM document_item WHERE nasId = :nasId AND profileId = :profileId AND mimeType = :mimeType ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getDocumentsByMimeType(nasId: String, profileId: String, mimeType: String): Flow<List<DocumentItem>>

    @Query("""
        SELECT * FROM document_item
        WHERE nasId = :nasId AND profileId = :profileId
          AND (name LIKE :query ESCAPE '\' OR path LIKE :query ESCAPE '\')
        ORDER BY name COLLATE NOCASE ASC, id ASC
    """)
    fun searchDocuments(nasId: String, profileId: String, query: String): Flow<List<DocumentItem>>

    @Query("SELECT COUNT(*) FROM document_item WHERE nasId = :nasId AND profileId = :profileId")
    suspend fun countDocuments(nasId: String, profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDocuments(documents: List<DocumentItem>): List<Long>

    @Update
    suspend fun updateDocument(document: DocumentItem): Int

    @Delete
    suspend fun deleteDocument(document: DocumentItem): Int

    @Query("DELETE FROM document_item WHERE id = :documentId")
    suspend fun deleteDocumentById(documentId: String): Int

    @Query("DELETE FROM document_item WHERE nasId = :nasId AND profileId = :profileId")
    suspend fun deleteAllDocumentsForNasAndProfile(nasId: String, profileId: String): Int

    @Query("DELETE FROM document_item")
    suspend fun deleteAllDocuments(): Int

    @Transaction
    suspend fun refreshDocuments(documents: List<DocumentItem>, nasId: String, profileId: String) {
        deleteAllDocumentsForNasAndProfile(nasId, profileId)
        insertAllDocuments(documents)
    }

    @Query("SELECT MAX(updatedAt) FROM document_item WHERE nasId = :nasId AND profileId = :profileId")
    suspend fun getLastUpdated(nasId: String, profileId: String): Long?

    // --- DocumentPage ---

    @Query("SELECT * FROM document_page WHERE documentId = :documentId ORDER BY pageNumber ASC")
    fun getPagesForDocument(documentId: String): Flow<List<DocumentPage>>

    @Query("SELECT * FROM document_page WHERE documentId = :documentId AND pageNumber = :pageNumber LIMIT 1")
    suspend fun getPage(documentId: String, pageNumber: Int): DocumentPage?

    @Query("SELECT COUNT(*) FROM document_page WHERE documentId = :documentId")
    suspend fun countPages(documentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: DocumentPage): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPages(pages: List<DocumentPage>): List<Long>

    @Update
    suspend fun updatePage(page: DocumentPage): Int

    @Delete
    suspend fun deletePage(page: DocumentPage): Int

    @Query("DELETE FROM document_page WHERE documentId = :documentId")
    suspend fun deletePagesForDocument(documentId: String): Int

    @Query("DELETE FROM document_page")
    suspend fun deleteAllPages(): Int

    @Transaction
    suspend fun refreshPages(documentId: String, pages: List<DocumentPage>) {
        deletePagesForDocument(documentId)
        insertAllPages(pages)
    }
}
