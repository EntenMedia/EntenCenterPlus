package de.entencenter.core.data.metadata.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbSearchResponse(
    @SerialName("page") val page: Int,
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("total_results") val totalResults: Int,
    @SerialName("results") val results: List<TmdbSearchItem> = emptyList()
)

@Serializable
data class TmdbSearchItem(
    @SerialName("id") val id: Int,
    @SerialName("media_type") val mediaType: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("profile_path") val profilePath: String? = null
) {
    val displayTitle: String
        get() = title ?: name ?: originalTitle ?: originalName ?: "Unbekannt"

    val releaseOrAirDate: String?
        get() = releaseDate ?: firstAirDate

    val isMovie: Boolean
        get() = mediaType == "movie"

    val isTv: Boolean
        get() = mediaType == "tv"

    val isPerson: Boolean
        get() = mediaType == "person"
}

@Serializable
data class TmdbMovieDetails(
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("belongs_to_collection") val belongsToCollection: TmdbCollection? = null,
    @SerialName("budget") val budget: Long? = null,
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerialName("homepage") val homepage: String? = null,
    @SerialName("id") val id: Int,
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("production_companies") val productionCompanies: List<TmdbProductionCompany> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<TmdbProductionCountry> = emptyList(),
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("revenue") val revenue: Long? = null,
    @SerialName("runtime") val runtime: Int? = null,
    @SerialName("spoken_languages") val spokenLanguages: List<TmdbSpokenLanguage> = emptyList(),
    @SerialName("status") val status: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("video") val video: Boolean = false,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null
)

@Serializable
data class TmdbCollection(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null
)

@Serializable
data class TmdbTvDetails(
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("created_by") val createdBy: List<TmdbCreatedBy> = emptyList(),
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerialName("homepage") val homepage: String? = null,
    @SerialName("id") val id: Int,
    @SerialName("in_production") val inProduction: Boolean = false,
    @SerialName("languages") val languages: List<String> = emptyList(),
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("last_episode_to_air") val lastEpisodeToAir: TmdbEpisode? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("next_episode_to_air") val nextEpisodeToAir: TmdbEpisode? = null,
    @SerialName("networks") val networks: List<TmdbNetwork> = emptyList(),
    @SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("production_companies") val productionCompanies: List<TmdbProductionCompany> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<TmdbProductionCountry> = emptyList(),
    @SerialName("seasons") val seasons: List<TmdbSeason> = emptyList(),
    @SerialName("spoken_languages") val spokenLanguages: List<TmdbSpokenLanguage> = emptyList(),
    @SerialName("status") val status: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null
)

@Serializable
data class TmdbSeason(
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_count") val episodeCount: Int? = null,
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("season_number") val seasonNumber: Int? = null
)

@Serializable
data class TmdbEpisode(
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("production_code") val productionCode: String? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("series_id") val seriesId: Int? = null,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    @SerialName("runtime") val runtime: Int? = null
)

@Serializable
data class TmdbGenre(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String
)

@Serializable
data class TmdbGenreListResponse(
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList()
)

@Serializable
data class TmdbVideo(
    @SerialName("id") val id: String,
    @SerialName("iso_639_1") val iso6391: String? = null,
    @SerialName("iso_3166_1") val iso31661: String? = null,
    @SerialName("key") val key: String,
    @SerialName("name") val name: String,
    @SerialName("official") val official: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("site") val site: String,
    @SerialName("size") val size: Int? = null,
    @SerialName("type") val type: String
)

@Serializable
data class TmdbVideoResponse(
    @SerialName("id") val id: Int? = null,
    @SerialName("results") val results: List<TmdbVideo> = emptyList()
)

@Serializable
data class TmdbImage(
    @SerialName("aspect_ratio") val aspectRatio: Double? = null,
    @SerialName("height") val height: Int? = null,
    @SerialName("file_path") val filePath: String,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    @SerialName("width") val width: Int? = null
)

@Serializable
data class TmdbImagesResponse(
    @SerialName("id") val id: Int,
    @SerialName("backdrops") val backdrops: List<TmdbImage> = emptyList(),
    @SerialName("posters") val posters: List<TmdbImage> = emptyList()
)

@Serializable
data class TmdbCast(
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("gender") val gender: Int? = null,
    @SerialName("id") val id: Int,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("name") val name: String,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("cast_id") val castId: Int? = null,
    @SerialName("character") val character: String? = null,
    @SerialName("credit_id") val creditId: String,
    @SerialName("order") val order: Int? = null
)

@Serializable
data class TmdbCrew(
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("gender") val gender: Int? = null,
    @SerialName("id") val id: Int,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("name") val name: String,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("credit_id") val creditId: String,
    @SerialName("department") val department: String? = null,
    @SerialName("job") val job: String? = null
)

@Serializable
data class TmdbCreditsResponse(
    @SerialName("id") val id: Int,
    @SerialName("cast") val cast: List<TmdbCast> = emptyList(),
    @SerialName("crew") val crew: List<TmdbCrew> = emptyList()
)

@Serializable
data class TmdbExternalIds(
    @SerialName("facebook_id") val facebookId: String? = null,
    @SerialName("freebase_id") val freebaseId: String? = null,
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("instagram_id") val instagramId: String? = null,
    @SerialName("tvdb_id") val tvdbId: String? = null,
    @SerialName("tvrage_id") val tvrageId: String? = null,
    @SerialName("twitter_id") val twitterId: String? = null,
    @SerialName("wikidata_id") val wikidataId: String? = null
)

@Serializable
data class TmdbSpokenLanguage(
    @SerialName("english_name") val englishName: String? = null,
    @SerialName("iso_639_1") val iso6391: String? = null,
    @SerialName("name") val name: String? = null
)

@Serializable
data class TmdbProductionCompany(
    @SerialName("id") val id: Int,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("name") val name: String,
    @SerialName("origin_country") val originCountry: String? = null
)

@Serializable
data class TmdbProductionCountry(
    @SerialName("iso_3166_1") val iso31661: String,
    @SerialName("name") val name: String
)

@Serializable
data class TmdbNetwork(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("origin_country") val originCountry: String? = null
)

@Serializable
data class TmdbCreatedBy(
    @SerialName("id") val id: Int,
    @SerialName("credit_id") val creditId: String,
    @SerialName("gender") val gender: Int? = null,
    @SerialName("name") val name: String,
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
data class TmdbKeyword(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String
)

@Serializable
data class TmdbKeywordResponse(
    @SerialName("page") val page: Int,
    @SerialName("results") val results: List<TmdbKeyword> = emptyList(),
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("total_results") val totalResults: Int
)

@Serializable
data class TmdbDiscoverResponse(
    @SerialName("page") val page: Int,
    @SerialName("results") val results: List<TmdbSearchItem> = emptyList(),
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("total_results") val totalResults: Int
)
