package de.entencenter.core.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Room-Entity für zwischengespeicherte Mediathek-Einträge (Katalog-Cache ohne lokale Mediendateien).
 *
 * Dieser Cache dient dem schnellen Start und Offline-Betrieb. Er enthält keine Binärdaten,
 * sondern nur Metadaten und Verweise auf das NAS. Alle Änderungen werden mit dem NAS
 * abgeglichen (siehe [de.entencenter.core.data.sync.SyncManager]).
 */
@Entity(
    tableName = "cached_media_item",
    indices = [
        Index(value = ["nas_id", "external_id"], unique = true),
        Index(value = ["nas_id"]),
        Index(value = ["media_type"]),
        Index(value = ["is_favorite"]),
        Index(value = ["is_watched"]),
        Index(value = ["updated_at"]),
        Index(value = ["title"])
    ]
)
@Serializable
data class CachedMediaItem(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "nas_id")
    val nasId: String,

    @ColumnInfo(name = "external_id")
    val externalId: String,

    @ColumnInfo(name = "profile_id")
    val profileId: String? = null,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "original_title")
    val originalTitle: String? = null,

    @ColumnInfo(name = "overview")
    val overview: String? = null,

    @ColumnInfo(name = "media_type")
    val mediaType: MediaType,

    @ColumnInfo(name = "genre")
    val genre: String? = null,

    @ColumnInfo(name = "release_year")
    val releaseYear: Int? = null,

    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int? = null,

    @ColumnInfo(name = "file_size_bytes")
    val fileSizeBytes: Long? = null,

    @ColumnInfo(name = "mime_type")
    val mimeType: String? = null,

    @ColumnInfo(name = "path")
    val path: String? = null,

    @ColumnInfo(name = "url")
    val url: String? = null,

    @ColumnInfo(name = "thumbnail_url")
    val thumbnailUrl: String? = null,

    @ColumnInfo(name = "poster_url")
    val posterUrl: String? = null,

    @ColumnInfo(name = "backdrop_url")
    val backdropUrl: String? = null,

    @ColumnInfo(name = "rating")
    val rating: Float? = null,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_watched")
    val isWatched: Boolean = false,

    @ColumnInfo(name = "watched_at")
    val watchedAt: Long? = null,

    @ColumnInfo(name = "play_position_ms")
    val playPositionMs: Long = 0,

    @ColumnInfo(name = "play_duration_ms")
    val playDurationMs: Long = 0,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "synced_at")
    val syncedAt: Long = 0,

    @ColumnInfo(name = "etag")
    val etag: String? = null,

    @ColumnInfo(name = "schema_version")
    val schemaVersion: Int = 1
) {

    /**
     * Erstellt eine Kopie mit aktualisiertem Zeitstempel und Synchronisationsstand.
     */
    fun markSynced(etag: String? = null): CachedMediaItem =
        copy(
            updatedAt = System.currentTimeMillis(),
            syncedAt = System.currentTimeMillis(),
            etag = etag
        )

    /**
     * Gibt zurück, ob der Eintrag als veraltet gilt und neu synchronisiert werden sollte.
     */
    fun isStale(maxAgeMs: Long): Boolean =
        System.currentTimeMillis() - updatedAt > maxAgeMs

    companion object {
        fun create(
            nasId: String,
            externalId: String,
            title: String,
            mediaType: MediaType,
            profileId: String? = null,
            originalTitle: String? = null,
            overview: String? = null,
            genre: String? = null,
            releaseYear: Int? = null,
            durationMinutes: Int? = null,
            fileSizeBytes: Long? = null,
            mimeType: String? = null,
            path: String? = null,
            url: String? = null,
            thumbnailUrl: String? = null,
            posterUrl: String? = null,
            backdropUrl: String? = null,
            rating: Float? = null,
            etag: String? = null
        ): CachedMediaItem = CachedMediaItem(
            nasId = nasId,
            externalId = externalId,
            profileId = profileId,
            title = title,
            originalTitle = originalTitle,
            overview = overview,
            mediaType = mediaType,
            genre = genre,
            releaseYear = releaseYear,
            durationMinutes = durationMinutes,
            fileSizeBytes = fileSizeBytes,
            mimeType = mimeType,
            path = path,
            url = url,
            thumbnailUrl = thumbnailUrl,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            rating = rating,
            etag = etag,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }
}

/**
 * Medientypen für den Katalog-Cache. Entspricht den Rubriken der App und ist
 * abwärtskompatibel zu EntenCenter2 erweiterbar.
 */
@Serializable
enum class MediaType {
    @SerialName("movie")
    MOVIE,

    @SerialName("series")
    SERIES,

    @SerialName("music")
    MUSIC,

    @SerialName("image")
    IMAGE,

    @SerialName("document")
    DOCUMENT,

    @SerialName("other")
    OTHER
}
