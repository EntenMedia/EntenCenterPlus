package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Ein Eintrag in der persönlichen Watchlist eines Benutzerprofils.
 *
 * Ein [WatchlistItem] verweist auf ein [MediaItem] über [mediaId] und speichert
 * den Zeitpunkt, zu dem der Titel hinzugefügt wurde ([addedAt]). Zusätzlich
 * werden denormalisierte Anzeigeinformationen ([title], [posterPath],
 * [mediaType]) gespeichert, damit die Watchlist auch ohne den vollen
 * MediaItem-Cache gerendert werden kann.
 *
 * Die Kombination aus [mediaId] und [userId] sollte eindeutig sein.
 */
@Serializable
@Entity(tableName = "watchlist_items")
data class WatchlistItem(
    @PrimaryKey(autoGenerate = true)
    @SerialName("id")
    val id: Long = 0,

    @SerialName("media_id")
    val mediaId: String,

    @SerialName("user_id")
    val userId: String,

    @SerialName("nas_id")
    val nasId: String? = null,

    @SerialName("title")
    val title: String,

    @SerialName("poster_path")
    val posterPath: String? = null,

    @SerialName("media_type")
    val mediaType: MediaType? = null,

    @SerialName("added_at")
    val addedAt: Long = System.currentTimeMillis(),

    @SerialName("position")
    val position: Int = 0,

    @SerialName("notes")
    val notes: String? = null
) {

    /**
     * Gibt eine lesbare Zusammenfassung für Logs zurück (ohne sensible Daten).
     */
    override fun toString(): String {
        return "WatchlistItem(id=$id, mediaId=$mediaId, userId=$userId, " +
                "title=$title, mediaType=$mediaType, addedAt=$addedAt, " +
                "position=$position)"
    }

    companion object {
        /**
         * Erstellt einen neuen [WatchlistItem]-Eintrag mit aktuellem Zeitstempel.
         */
        fun create(
            mediaId: String,
            userId: String,
            title: String,
            nasId: String? = null,
            posterPath: String? = null,
            mediaType: MediaType? = null,
            position: Int = 0,
            notes: String? = null
        ): WatchlistItem = WatchlistItem(
            mediaId = mediaId,
            userId = userId,
            title = title,
            nasId = nasId,
            posterPath = posterPath,
            mediaType = mediaType,
            addedAt = System.currentTimeMillis(),
            position = position,
            notes = notes
        )
    }
}
