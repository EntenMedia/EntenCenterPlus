package de.entencenter.core.data.metadata.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Antwortmodell für die iTunes Search- und Lookup-API.
 *
 * Die iTunes-API liefert ein einheitliches Ergebnis-Objekt, das je nach [wrapperType]
 * Künstler, Alben, Titel, Podcasts oder andere Medientypen repräsentieren kann.
 * Alle Felder sind optional, da die API je nach Suchanfrage und Entität unterschiedliche
 * Eigenschaften zurückgibt.
 */
@Serializable
data class ItunesResponse(
    @SerialName("resultCount")
    val resultCount: Int,

    @SerialName("results")
    val results: List<ItunesResult> = emptyList()
) {

    companion object {
        fun empty() = ItunesResponse(resultCount = 0, results = emptyList())
    }
}

/**
 * Einzelnes Ergebnis der iTunes-API.
 *
 * Enthält alle gängigen Felder für Musik, Filme, TV-Sendungen, Podcasts und Bücher.
 * Felder, die für den jeweiligen [wrapperType] nicht relevant sind, sind null.
 */
@Serializable
data class ItunesResult(
    @SerialName("wrapperType")
    val wrapperType: String? = null,

    @SerialName("kind")
    val kind: String? = null,

    @SerialName("artistId")
    val artistId: Long? = null,

    @SerialName("collectionId")
    val collectionId: Long? = null,

    @SerialName("trackId")
    val trackId: Long? = null,

    @SerialName("artistName")
    val artistName: String? = null,

    @SerialName("collectionName")
    val collectionName: String? = null,

    @SerialName("trackName")
    val trackName: String? = null,

    @SerialName("collectionCensoredName")
    val collectionCensoredName: String? = null,

    @SerialName("trackCensoredName")
    val trackCensoredName: String? = null,

    @SerialName("artistViewUrl")
    val artistViewUrl: String? = null,

    @SerialName("collectionViewUrl")
    val collectionViewUrl: String? = null,

    @SerialName("trackViewUrl")
    val trackViewUrl: String? = null,

    @SerialName("previewUrl")
    val previewUrl: String? = null,

    @SerialName("artworkUrl30")
    val artworkUrl30: String? = null,

    @SerialName("artworkUrl60")
    val artworkUrl60: String? = null,

    @SerialName("artworkUrl100")
    val artworkUrl100: String? = null,

    @SerialName("collectionPrice")
    val collectionPrice: Double? = null,

    @SerialName("trackPrice")
    val trackPrice: Double? = null,

    @SerialName("releaseDate")
    val releaseDate: String? = null,

    @SerialName("collectionExplicitness")
    val collectionExplicitness: String? = null,

    @SerialName("trackExplicitness")
    val trackExplicitness: String? = null,

    @SerialName("discCount")
    val discCount: Int? = null,

    @SerialName("discNumber")
    val discNumber: Int? = null,

    @SerialName("trackCount")
    val trackCount: Int? = null,

    @SerialName("trackNumber")
    val trackNumber: Int? = null,

    @SerialName("trackTimeMillis")
    val trackTimeMillis: Long? = null,

    @SerialName("country")
    val country: String? = null,

    @SerialName("currency")
    val currency: String? = null,

    @SerialName("primaryGenreName")
    val primaryGenreName: String? = null,

    @SerialName("isStreamable")
    val isStreamable: Boolean? = null,

    @SerialName("contentAdvisoryRating")
    val contentAdvisoryRating: String? = null,

    @SerialName("primaryGenreId")
    val primaryGenreId: Int? = null,

    @SerialName("contentRating")
    val contentRating: String? = null,

    @SerialName("shortDescription")
    val shortDescription: String? = null,

    @SerialName("longDescription")
    val longDescription: String? = null,

    @SerialName("episodeContentRating")
    val episodeContentRating: String? = null,

    @SerialName("episodeFileExtension")
    val episodeFileExtension: String? = null,

    @SerialName("episodeGuid")
    val episodeGuid: String? = null,

    @SerialName("feedUrl")
    val feedUrl: String? = null,

    @SerialName("genreIds")
    val genreIds: List<String>? = null,

    @SerialName("collectionArtistId")
    val collectionArtistId: Long? = null,

    @SerialName("collectionArtistName")
    val collectionArtistName: String? = null,

    @SerialName("collectionArtistViewUrl")
    val collectionArtistViewUrl: String? = null,

    @SerialName("collectionHdPrice")
    val collectionHdPrice: Double? = null,

    @SerialName("collectionHdRentalPrice")
    val collectionHdRentalPrice: Double? = null,

    @SerialName("trackHdPrice")
    val trackHdPrice: Double? = null,

    @SerialName("trackHdRentalPrice")
    val trackHdRentalPrice: Double? = null,

    @SerialName("trackRentalPrice")
    val trackRentalPrice: Double? = null,

    @SerialName("hdTrackId")
    val hdTrackId: Long? = null
) {

    /** Gibt zurück, ob es sich um einen Künstler-Eintrag handelt. */
    val isArtist: Boolean get() = wrapperType == "artist"

    /** Gibt zurück, ob es sich um eine Sammlung (Album, TV-Staffel, Buch usw.) handelt. */
    val isCollection: Boolean get() = wrapperType == "collection"

    /** Gibt zurück, ob es sich um einen Track (Lied, Video, Podcast-Episode usw.) handelt. */
    val isTrack: Boolean get() = wrapperType == "track"

    /** Titel für die Anzeige im UI. */
    val displayTitle: String
        get() = trackName
            ?: collectionName
            ?: artistName
            ?: "Unbekannt"

    /** Untertitel für die Anzeige (Künstler oder Sammlung). */
    val displaySubtitle: String?
        get() = if (isTrack) artistName ?: collectionName else collectionArtistName

    /** Beste verfügbare Cover-URL. */
    val artworkUrl: String?
        get() = artworkUrl100 ?: artworkUrl60 ?: artworkUrl30

    /** Dauer in Sekunden, falls vorhanden. */
    val durationSeconds: Int?
        get() = trackTimeMillis?.let { (it / 1000).toInt() }

    /** Preis für die Anzeige (Track- oder Sammlungspreis). */
    val displayPrice: String?
        get() {
            val price = if (isTrack) trackPrice else collectionPrice
            val curr = currency ?: "EUR"
            return price?.let { "$curr $it" }
        }

    override fun toString(): String {
        return "ItunesResult(wrapperType=$wrapperType, kind=$kind, " +
                "trackId=$trackId, collectionId=$collectionId, artistId=$artistId, " +
                "displayTitle=$displayTitle, artistName=$artistName, " +
                "collectionName=$collectionName, trackName=$trackName)"
    }
}
