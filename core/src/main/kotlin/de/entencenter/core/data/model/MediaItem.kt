package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

@Serializable
enum class MediaType {
    @SerialName("movie") MOVIE,
    @SerialName("series") SERIES,
    @SerialName("episode") EPISODE,
    @SerialName("music") MUSIC,
    @SerialName("album") ALBUM,
    @SerialName("track") TRACK,
    @SerialName("image") IMAGE,
    @SerialName("document") DOCUMENT,
    @SerialName("other") OTHER
}

@Serializable
enum class MediaStatus {
    @SerialName("unknown") UNKNOWN,
    @SerialName("available") AVAILABLE,
    @SerialName("offline") OFFLINE,
    @SerialName("error") ERROR,
    @SerialName("syncing") SYNCING
}

@Serializable
data class Chapter(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("start_time_ms") val startTimeMs: Long,
    @SerialName("end_time_ms") val endTimeMs: Long = -1
)

@Serializable
data class Bookmark(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("time_ms") val timeMs: Long,
    @SerialName("created_at") val createdAt: Long
)

@Serializable
data class MediaItem(
    @SerialName("id") val id: String,
    @SerialName("nas_id") val nasId: String? = null,
    @SerialName("library_id") val libraryId: String? = null,
    @SerialName("path") val path: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("mime_type") val mimeType: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
    @SerialName("checksum") val checksum: String? = null,
    @SerialName("type") val type: MediaType = MediaType.OTHER,
    @SerialName("status") val status: MediaStatus = MediaStatus.UNKNOWN,
    @SerialName("title") val title: String,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("sort_title") val sortTitle: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("fanart_path") val fanartPath: String? = null,
    @SerialName("genres") val genres: List<String> = emptyList(),
    @SerialName("studios") val studios: List<String> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<String> = emptyList(),
    @SerialName("spoken_languages") val spokenLanguages: List<String> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("release_date_epoch_ms") val releaseDateEpochMs: Long? = null,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    @SerialName("my_rating") val myRating: Double? = null,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
    @SerialName("is_watchlisted") val isWatchlisted: Boolean = false,
    @SerialName("is_seen") val isSeen: Boolean = false,
    @SerialName("seen_date_epoch_ms") val seenDateEpochMs: Long? = null,
    @SerialName("play_position_ms") val playPositionMs: Long = 0,
    @SerialName("total_play_count") val totalPlayCount: Int = 0,
    @SerialName("last_played_epoch_ms") val lastPlayedEpochMs: Long? = null,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("external_id") val externalId: String? = null,
    @SerialName("external_source") val externalSource: String? = null,
    @SerialName("external_url") val externalUrl: String? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("series_id") val seriesId: String? = null,
    @SerialName("series_title") val seriesTitle: String? = null,
    @SerialName("artist") val artist: String? = null,
    @SerialName("album") val album: String? = null,
    @SerialName("track_number") val trackNumber: Int? = null,
    @SerialName("disc_number") val discNumber: Int? = null,
    @SerialName("year") val year: Int? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("subtitle_language") val subtitleLanguage: String? = null,
    @SerialName("audio_language") val audioLanguage: String? = null,
    @SerialName("resolution") val resolution: String? = null,
    @SerialName("codec") val codec: String? = null,
    @SerialName("container") val container: String? = null,
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("width") val width: Int? = null,
    @SerialName("height") val height: Int? = null,
    @SerialName("frame_rate") val frameRate: Double? = null,
    @SerialName("is_drm_protected") val isDrmProtected: Boolean = false,
    @SerialName("is_recordable") val isRecordable: Boolean = true,
    @SerialName("drm_license_url") val drmLicenseUrl: String? = null,
    @SerialName("drm_scheme") val drmScheme: String? = null,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("hidden") val hidden: Boolean = false,
    @SerialName("parental_control_fsk") val parentalControlFsk: Int? = null,
    @SerialName("content_rating") val contentRating: String? = null,
    @SerialName("trailer_url") val trailerUrl: String? = null,
    @SerialName("subtitle_urls") val subtitleUrls: List<String> = emptyList(),
    @SerialName("chapter_list") val chapterList: List<Chapter> = emptyList(),
    @SerialName("bookmarks") val bookmarks: List<Bookmark> = emptyList()
) {

    val isEpisode: Boolean
        get() = type == MediaType.EPISODE

    val isSeries: Boolean
        get() = type == MediaType.SERIES

    val isMovie: Boolean
        get() = type == MediaType.MOVIE

    val isMusic: Boolean
        get() = type == MediaType.MUSIC || type == MediaType.ALBUM || type == MediaType.TRACK

    val isImage: Boolean
        get() = type == MediaType.IMAGE

    val isDocument: Boolean
        get() = type == MediaType.DOCUMENT

    val displayTitle: String
        get() = title.takeIf { it.isNotBlank() } ?: originalTitle ?: "Ohne Titel"

    val durationMs: Long
        get() = (durationMinutes ?: 0) * 60_000L

    val isFullyPlayed: Boolean
        get() = isSeen || durationMs > 0 && playPositionMs >= durationMs

    val progressPercent: Float
        get() = if (durationMs <= 0) 0f else (playPositionMs.toFloat() / durationMs) * 100f

    val formattedDuration: String
        get() {
            val minutes = durationMinutes ?: return "Unbekannt"
            val hours = minutes / 60
            val remainingMinutes = minutes % 60
            return if (hours > 0) "$hours Std $remainingMinutes Min" else "$remainingMinutes Min"
        }

    fun withUpdatedAt(updatedAt: Long = System.currentTimeMillis()): MediaItem = copy(updatedAt = updatedAt)

    fun withPlayPosition(positionMs: Long, played: Boolean = true): MediaItem {
        val now = System.currentTimeMillis()
        val finished = durationMs > 0 && positionMs >= durationMs - 60_000
        return copy(
            playPositionMs = positionMs,
            lastPlayedEpochMs = if (played) now else lastPlayedEpochMs,
            totalPlayCount = if (played && finished) totalPlayCount + 1 else totalPlayCount,
            isSeen = if (played && finished) true else isSeen,
            seenDateEpochMs = if (played && finished) now else seenDateEpochMs,
            updatedAt = now
        )
    }

    fun toggleFavorite(): MediaItem = copy(isFavorite = !isFavorite, updatedAt = System.currentTimeMillis())

    fun toggleWatchlist(): MediaItem = copy(isWatchlisted = !isWatchlisted, updatedAt = System.currentTimeMillis())

    fun markSeen(seen: Boolean = true): MediaItem = copy(
        isSeen = seen,
        seenDateEpochMs = if (seen) System.currentTimeMillis() else null,
        updatedAt = System.currentTimeMillis()
    )

    fun toJson(): String = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): MediaItem = Json.decodeFromString(json)
    }
}
