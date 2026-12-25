package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json

@Serializable
@Entity(
    tableName = "media_metadata",
    indices = [Index(value = ["media_id", "source"], unique = true)]
)
@TypeConverters(MediaMetadataConverters::class)
data class MediaMetadata(
    @PrimaryKey(autoGenerate = true)
    @SerialName("id") val id: Long = 0,

    @SerialName("media_id") val mediaId: String,
    @SerialName("source") val source: MetadataSource,
    @SerialName("external_id") val externalId: String?,
    @SerialName("title") val title: String?,
    @SerialName("original_title") val originalTitle: String?,
    @SerialName("overview") val overview: String?,
    @SerialName("tagline") val tagline: String?,
    @SerialName("poster_path") val posterPath: String?,
    @SerialName("backdrop_path") val backdropPath: String?,
    @SerialName("logo_path") val logoPath: String?,
    @SerialName("release_date") val releaseDate: String?,
    @SerialName("release_date_epoch_ms") val releaseDateEpochMs: Long?,
    @SerialName("duration_minutes") val durationMinutes: Int?,
    @SerialName("rating") val rating: Double?,
    @SerialName("vote_count") val voteCount: Int?,
    @SerialName("genres") val genres: List<String>,
    @SerialName("studios") val studios: List<String>,
    @SerialName("production_countries") val productionCountries: List<String>,
    @SerialName("spoken_languages") val spokenLanguages: List<String>,
    @SerialName("original_language") val originalLanguage: String?,
    @SerialName("cast") val cast: List<CastMember>,
    @SerialName("crew") val crew: List<CrewMember>,
    @SerialName("trailer_url") val trailerUrl: String?,
    @SerialName("trailer_key") val trailerKey: String?,
    @SerialName("trailer_site") val trailerSite: String?,
    @SerialName("homepage") val homepage: String?,
    @SerialName("wikipedia_url") val wikipediaUrl: String?,
    @SerialName("wikipedia_extract") val wikipediaExtract: String?,
    @SerialName("itunes_artist_name") val itunesArtistName: String?,
    @SerialName("itunes_collection_name") val itunesCollectionName: String?,
    @SerialName("itunes_track_name") val itunesTrackName: String?,
    @SerialName("itunes_artwork_url") val itunesArtworkUrl: String?,
    @SerialName("tvmaze_name") val tvmazeName: String?,
    @SerialName("tvmaze_summary") val tvmazeSummary: String?,
    @SerialName("tvmaze_image_url") val tvmazeImageUrl: String?,
    @SerialName("last_updated_epoch_ms") val lastUpdatedEpochMs: Long = System.currentTimeMillis(),
    @SerialName("fetched_at") val fetchedAt: Long = System.currentTimeMillis(),
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("raw_json") val rawJson: String?
) {

    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() }
            ?: originalTitle
            ?: tvmazeName
            ?: itunesTrackName
            ?: itunesCollectionName
            ?: itunesArtistName
            ?: "Ohne Titel"

    val hasPoster: Boolean
        get() = posterPath.isNullOrBlank().not()

    val hasBackdrop: Boolean
        get() = backdropPath.isNullOrBlank().not()

    val formattedDuration: String
        get() {
            val minutes = durationMinutes ?: return "Unbekannt"
            val hours = minutes / 60
            val remainingMinutes = minutes % 60
            return if (hours > 0) "$hours Std $remainingMinutes Min" else "$remainingMinutes Min"
        }

    fun mergedWith(other: MediaMetadata): MediaMetadata {
        return copy(
            id = this.id,
            mediaId = this.mediaId,
            source = this.source,
            externalId = this.externalId ?: other.externalId,
            title = this.title ?: other.title,
            originalTitle = this.originalTitle ?: other.originalTitle,
            overview = this.overview ?: other.overview,
            tagline = this.tagline ?: other.tagline,
            posterPath = this.posterPath ?: other.posterPath,
            backdropPath = this.backdropPath ?: other.backdropPath,
            logoPath = this.logoPath ?: other.logoPath,
            releaseDate = this.releaseDate ?: other.releaseDate,
            releaseDateEpochMs = this.releaseDateEpochMs ?: other.releaseDateEpochMs,
            durationMinutes = this.durationMinutes ?: other.durationMinutes,
            rating = this.rating ?: other.rating,
            voteCount = this.voteCount ?: other.voteCount,
            genres = if (this.genres.isNotEmpty()) this.genres else other.genres,
            studios = if (this.studios.isNotEmpty()) this.studios else other.studios,
            productionCountries = if (this.productionCountries.isNotEmpty()) this.productionCountries else other.productionCountries,
            spokenLanguages = if (this.spokenLanguages.isNotEmpty()) this.spokenLanguages else other.spokenLanguages,
            originalLanguage = this.originalLanguage ?: other.originalLanguage,
            cast = if (this.cast.isNotEmpty()) this.cast else other.cast,
            crew = if (this.crew.isNotEmpty()) this.crew else other.crew,
            trailerUrl = this.trailerUrl ?: other.trailerUrl,
            trailerKey = this.trailerKey ?: other.trailerKey,
            trailerSite = this.trailerSite ?: other.trailerSite,
            homepage = this.homepage ?: other.homepage,
            wikipediaUrl = this.wikipediaUrl ?: other.wikipediaUrl,
            wikipediaExtract = this.wikipediaExtract ?: other.wikipediaExtract,
            itunesArtistName = this.itunesArtistName ?: other.itunesArtistName,
            itunesCollectionName = this.itunesCollectionName ?: other.itunesCollectionName,
            itunesTrackName = this.itunesTrackName ?: other.itunesTrackName,
            itunesArtworkUrl = this.itunesArtworkUrl ?: other.itunesArtworkUrl,
            tvmazeName = this.tvmazeName ?: other.tvmazeName,
            tvmazeSummary = this.tvmazeSummary ?: other.tvmazeSummary,
            tvmazeImageUrl = this.tvmazeImageUrl ?: other.tvmazeImageUrl,
            lastUpdatedEpochMs = System.currentTimeMillis(),
            fetchedAt = this.fetchedAt,
            updatedAt = System.currentTimeMillis(),
            rawJson = this.rawJson ?: other.rawJson
        )
    }
}

@Serializable
enum class MetadataSource {
    @SerialName("tmdb") TMDB,
    @SerialName("itunes") ITUNES,
    @SerialName("tvmaze") TVMAZE,
    @SerialName("wikipedia") WIKIPEDIA,
    @SerialName("manual") MANUAL,
    @SerialName("aggregated") AGGREGATED
}

@Serializable
data class CastMember(
    @SerialName("id") val id: String?,
    @SerialName("name") val name: String,
    @SerialName("character") val character: String?,
    @SerialName("profile_path") val profilePath: String?,
    @SerialName("order") val order: Int = 0
)

@Serializable
data class CrewMember(
    @SerialName("id") val id: String?,
    @SerialName("name") val name: String,
    @SerialName("job") val job: String?,
    @SerialName("department") val department: String?,
    @SerialName("profile_path") val profilePath: String?
)

object MediaMetadataConverters {

    private val json = Json { ignoreUnknownKeys = true }

    fun stringListToJson(value: List<String>?): String? = value?.let { json.encodeToString(it) }

    fun jsonToStringList(value: String?): List<String> = value?.let { json.decodeFromString(it) } ?: emptyList()

    fun castMemberListToJson(value: List<CastMember>?): String? = value?.let { json.encodeToString(it) }

    fun jsonToCastMemberList(value: String?): List<CastMember> = value?.let { json.decodeFromString(it) } ?: emptyList()

    fun crewMemberListToJson(value: List<CrewMember>?): String? = value?.let { json.encodeToString(it) }

    fun jsonToCrewMemberList(value: String?): List<CrewMember> = value?.let { json.decodeFromString(it) } ?: emptyList()

    fun metadataSourceToJson(value: MetadataSource?): String? = value?.let { json.encodeToString(it) }

    fun jsonToMetadataSource(value: String?): MetadataSource = value?.let { json.decodeFromString(it) } ?: MetadataSource.MANUAL
}
