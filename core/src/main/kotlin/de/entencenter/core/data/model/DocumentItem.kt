package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

/**
 * Vorschau-Status eines Dokuments im lokalen Cache oder beim Streaming vom NAS.
 */
enum class PreviewStatus {
    UNKNOWN,
    LOADING,
    READY,
    FAILED,
    NOT_SUPPORTED
}

/**
 * Datenmodell für ein Dokument (PDF, Office) vom NAS.
 *
 * Enthält Pfad, MIME-Typ, Seitenanzahl und den aktuellen Vorschau-Status.
 * Alle Felder sind serialisierbar, damit das Modell über Prozessgrenzen und
 * in den lokalen Room-Cache überführt werden kann.
 */
@Serializable
data class DocumentItem(
    val id: String,
    val nasId: String,
    val profileId: String,
    val path: String,
    val name: String,
    val mimeType: String,
    val pageCount: Int,
    val previewStatus: PreviewStatus,
    val sizeInBytes: Long,
    val lastModified: Long,
    val thumbnailPath: String? = null,
    val localCachePath: String? = null,
    val isAvailableOffline: Boolean = false,
    val checksum: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {

    /**
     * Gibt zurück, ob das Dokument ein PDF ist.
     */
    fun isPdf(): Boolean = mimeType.equals("application/pdf", ignoreCase = true)

    /**
     * Gibt zurück, ob das Dokument ein Office-Dokument ist (DOCX, XLSX, PPTX).
     */
    fun isOfficeDocument(): Boolean =
        mimeType.contains("wordprocessingml", ignoreCase = true) ||
            mimeType.contains("spreadsheetml", ignoreCase = true) ||
            mimeType.contains("presentationml", ignoreCase = true)

    /**
     * Erzeugt eine Kopie mit aktualisiertem Vorschau-Status und Zeitstempel.
     */
    fun withPreviewStatus(status: PreviewStatus): DocumentItem =
        copy(previewStatus = status, updatedAt = System.currentTimeMillis())

    /**
     * Erzeugt eine Kopie mit lokalem Cache-Pfad und Offline-Verfügbarkeit.
     */
    fun withLocalCache(cachePath: String, available: Boolean): DocumentItem =
        copy(localCachePath = cachePath, isAvailableOffline = available, updatedAt = System.currentTimeMillis())

    /**
     * Erzeugt eine Kopie mit neuem Thumbnail-Pfad.
     */
    fun withThumbnailPath(thumbnailPath: String?): DocumentItem =
        copy(thumbnailPath = thumbnailPath, updatedAt = System.currentTimeMillis())
}
