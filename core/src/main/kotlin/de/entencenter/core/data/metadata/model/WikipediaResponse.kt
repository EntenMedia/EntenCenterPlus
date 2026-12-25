package de.entencenter.core.data.metadata.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Antwortmodell für die Wikipedia DE API (Action API und REST).
 *
 * Die Modelle decken die wichtigsten Felder für Metadaten ab:
 * Seitenzusammenfassung (extract), Vorschaubild (thumbnail), Titel, Seite-ID und URL.
 * Alle Felder sind optional, da die Wikipedia-API je nach Endpunkt und Seite
 * unterschiedliche Felder liefert und unbekannte Schlüssel ignoriert werden.
 */

@Serializable
data class WikipediaResponse(
    @SerialName("batchcomplete")
    val batchComplete: String? = null,
    @SerialName("query")
    val query: WikipediaQuery? = null
) {

    @Serializable
    data class WikipediaQuery(
        @SerialName("pages")
        val pages: Map<String, WikipediaPage> = emptyMap()
    ) {

        /**
         * Gibt die erste Seite zurück, falls vorhanden. Die Wikipedia-API liefert
         * die Seiten als Map mit der Seiten-ID als Schlüssel.
         */
        fun firstPage(): WikipediaPage? = pages.values.firstOrNull()
    }

    @Serializable
    data class WikipediaPage(
        @SerialName("pageid")
        val pageId: Int = 0,
        @SerialName("ns")
        val ns: Int = 0,
        @SerialName("title")
        val title: String = "",
        @SerialName("extract")
        val extract: String? = null,
        @SerialName("thumbnail")
        val thumbnail: WikipediaThumbnail? = null,
        @SerialName("pageimage")
        val pageImage: String? = null,
        @SerialName("fullurl")
        val fullUrl: String? = null,
        @SerialName("extracthtml")
        val extractHtml: String? = null
    ) {

        /**
         * Gibt die URL zur Wikipedia-Seite zurück oder null, wenn keine vorhanden ist.
         */
        fun pageUrl(): String? = fullUrl

        /**
         * Gibt die URL zum Vorschaubild zurück oder null.
         */
        fun thumbnailUrl(): String? = thumbnail?.source
    }

    @Serializable
    data class WikipediaThumbnail(
        @SerialName("source")
        val source: String? = null,
        @SerialName("width")
        val width: Int = 0,
        @SerialName("height")
        val height: Int = 0
    )
}

/**
 * Antwortmodell für die Wikipedia-Suche (REST-Endpunkt /w/rest.php/v1/search/page).
 */
@Serializable
data class WikipediaSearchResponse(
    @SerialName("pages")
    val pages: List<WikipediaSearchPage> = emptyList(),
    @SerialName("total")
    val total: Int = 0,
    @SerialName("more_pages_available")
    val morePagesAvailable: Boolean = false
) {

    @Serializable
    data class WikipediaSearchPage(
        @SerialName("id")
        val id: Int = 0,
        @SerialName("key")
        val key: String = "",
        @SerialName("title")
        val title: String = "",
        @SerialName("excerpt")
        val excerpt: String? = null,
        @SerialName("thumbnail")
        val thumbnail: WikipediaSearchThumbnail? = null,
        @SerialName("pageimage")
        val pageImage: String? = null,
        @SerialName("description")
        val description: String? = null,
        @SerialName("url")
        val url: String? = null
    ) {

        fun pageUrl(): String? = url
        fun thumbnailUrl(): String? = thumbnail?.source
    }

    @Serializable
    data class WikipediaSearchThumbnail(
        @SerialName("source")
        val source: String? = null,
        @SerialName("width")
        val width: Int = 0,
        @SerialName("height")
        val height: Int = 0
    )
}
