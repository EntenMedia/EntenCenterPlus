package de.entencenter.core.data.metadata.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TvmazeSearchResult(
    @SerialName("score") val score: Double,
    @SerialName("show") val show: TvmazeShow
)

@Serializable
data class TvmazeShow(
    @SerialName("id") val id: Int,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("genres") val genres: List<String> = emptyList(),
    @SerialName("status") val status: String? = null,
    @SerialName("runtime") val runtime: Int? = null,
    @SerialName("premiered") val premiered: String? = null,
    @SerialName("ended") val ended: String? = null,
    @SerialName("officialSite") val officialSite: String? = null,
    @SerialName("schedule") val schedule: TvmazeSchedule? = null,
    @SerialName("rating") val rating: TvmazeRating? = null,
    @SerialName("weight") val weight: Int? = null,
    @SerialName("network") val network: TvmazeNetwork? = null,
    @SerialName("webChannel") val webChannel: TvmazeWebChannel? = null,
    @SerialName("dvdCountry") val dvdCountry: String? = null,
    @SerialName("externals") val externals: TvmazeExternals? = null,
    @SerialName("image") val image: TvmazeImage? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("updated") val updated: Long? = null,
    @SerialName("_links") val links: TvmazeLinks? = null,
    @SerialName("_embedded") val embedded: TvmazeEmbedded? = null
)

@Serializable
data class TvmazeSchedule(
    @SerialName("time") val time: String? = null,
    @SerialName("days") val days: List<String> = emptyList()
)

@Serializable
data class TvmazeRating(
    @SerialName("average") val average: Double? = null
)

@Serializable
data class TvmazeNetwork(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("country") val country: TvmazeCountry? = null
)

@Serializable
data class TvmazeCountry(
    @SerialName("name") val name: String,
    @SerialName("code") val code: String,
    @SerialName("timezone") val timezone: String
)

@Serializable
data class TvmazeWebChannel(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("country") val country: TvmazeCountry? = null
)

@Serializable
data class TvmazeExternals(
    @SerialName("tvrage") val tvrage: Int? = null,
    @SerialName("thetvdb") val thetvdb: Int? = null,
    @SerialName("imdb") val imdb: String? = null,
    @SerialName("themoviedb") val themoviedb: Int? = null
)

@Serializable
data class TvmazeImage(
    @SerialName("medium") val medium: String? = null,
    @SerialName("original") val original: String? = null
)

@Serializable
data class TvmazeLinks(
    @SerialName("self") val self: TvmazeLink? = null,
    @SerialName("previousepisode") val previousEpisode: TvmazeLink? = null,
    @SerialName("nextepisode") val nextEpisode: TvmazeLink? = null
)

@Serializable
data class TvmazeLink(
    @SerialName("href") val href: String
)

@Serializable
data class TvmazeEmbedded(
    @SerialName("seasons") val seasons: List<TvmazeSeason> = emptyList(),
    @SerialName("episodes") val episodes: List<TvmazeEpisode> = emptyList()
)

@Serializable
data class TvmazeSeason(
    @SerialName("id") val id: Int,
    @SerialName("url") val url: String,
    @SerialName("number") val number: Int,
    @SerialName("name") val name: String? = null,
    @SerialName("episodeOrder") val episodeOrder: Int? = null,
    @SerialName("premiereDate") val premiereDate: String? = null,
    @SerialName("endDate") val endDate: String? = null,
    @SerialName("network") val network: TvmazeNetwork? = null,
    @SerialName("webChannel") val webChannel: TvmazeWebChannel? = null,
    @SerialName("image") val image: TvmazeImage? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("_links") val links: TvmazeLinks? = null
)

@Serializable
data class TvmazeEpisode(
    @SerialName("id") val id: Int,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String,
    @SerialName("season") val season: Int,
    @SerialName("number") val number: Int,
    @SerialName("type") val type: String? = null,
    @SerialName("airdate") val airdate: String? = null,
    @SerialName("airstamp") val airstamp: String? = null,
    @SerialName("runtime") val runtime: Int? = null,
    @SerialName("rating") val rating: TvmazeRating? = null,
    @SerialName("image") val image: TvmazeImage? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("_links") val links: TvmazeLinks? = null,
    @SerialName("_embedded") val embedded: TvmazeEpisodeEmbedded? = null
)

@Serializable
data class TvmazeEpisodeEmbedded(
    @SerialName("show") val show: TvmazeShow
)
