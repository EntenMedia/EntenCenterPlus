package de.entencenter.core.data.repository

import android.graphics.Bitmap
import de.entencenter.core.data.model.DocumentItem
import de.entencenter.core.data.model.DocumentPage
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {

    /**
     * Lädt alle Dokumente aus einem NAS-Ordner.
     * [folderPath] kann null sein, um den Stammordner des konfigurierten Dokumentenbereichs zu laden.
     */
    suspend fun loadDocuments(folderPath: String?): List<DocumentItem>

    /**
     * Beobachtet Dokumente in einem Ordner über den lokalen Room-Cache.
     */
    fun observeDocuments(folderPath: String?): Flow<List<DocumentItem>>

    /**
     * Gibt ein einzelnes Dokument anhand seiner ID zurück oder null, falls nicht vorhanden.
     */
    suspend fun getDocumentItem(documentId: String): DocumentItem?

    /**
     * Lädt die Seiteninformationen für ein Dokument (z. B. PDF-Seitenanzahl, Vorschaustatus).
     */
    suspend fun loadDocumentPages(documentItem: DocumentItem): List<DocumentPage>

    /**
     * Rendert eine einzelne Dokumentseite als Bitmap in der gewünschten maximalen Größe.
     * Gibt null zurück, wenn die Seite nicht gerendert werden kann.
     */
    suspend fun renderDocumentPage(page: DocumentPage, maxWidth: Int, maxHeight: Int): Bitmap?

    /**
     * Erzeugt eine Vorschau für ein Dokument und cached sie lokal.
     * Gibt true zurück, wenn die Vorschau erfolgreich erstellt wurde.
     */
    suspend fun generatePreview(documentItem: DocumentItem): Boolean

    /**
     * Gibt zurück, ob für das Dokument bereits eine lokale Vorschau vorliegt.
     */
    suspend fun hasPreview(documentItem: DocumentItem): Boolean

    /**
     * Sucht Dokumente nach Dateinamen oder Metadaten.
     */
    suspend fun searchDocuments(query: String): List<DocumentItem>

    /**
     * Gibt die von der App unterstützten Dokument-MIME-Typen zurück.
     */
    fun getSupportedMimeTypes(): Set<String>

    /**
     * Prüft, ob ein MIME-Typ als Dokument unterstützt wird.
     */
    fun isSupportedDocument(mimeType: String): Boolean

    /**
     * Löscht den lokalen Cache und die Vorschau für ein einzelnes Dokument.
     */
    suspend fun clearDocumentCache(documentItem: DocumentItem): Boolean

    /**
     * Löscht den gesamten Dokument-Vorschau-Cache und gibt die Anzahl der gelöschten Dateien zurück.
     */
    suspend fun clearAllDocumentCache(): Int
}
