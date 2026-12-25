package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Ein von einem Benutzerprofil ausgeblendeter Titel.
 *
 * Ein ausgeblendeter Titel wird in der persönlichen Ansicht des betreffenden Profils nicht mehr
 * angezeigt, bleibt aber in der Mediathek und für andere Profile erhalten. Die Ausblendung ist
 * profil- und nas-spezifisch und wird über [HiddenTitleDao] verwaltet.
 */
@Serializable
@Entity(tableName = "hidden_titles")
data class HiddenTitle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** ID des Benutzerprofils, das den Titel ausgeblendet hat. */
    val profileId: String,

    /** ID des NAS, zu dem der ausgeblendete Titel gehört. */
    val nasId: String,

    /** ID des ausgeblendeten Medienelements ([MediaItem.id]). */
    val mediaItemId: String,

    /** Unix-Zeitstempel in Millisekunden, wann der Titel ausgeblendet wurde. */
    val hiddenAt: Long = System.currentTimeMillis(),

    /** Optionaler, freitextlicher Grund für das Ausblenden. */
    val reason: String? = null
) {

    fun toJson(): String = Json.encodeToString(HiddenTitle.serializer(), this)

    companion object {
        fun fromJson(json: String): HiddenTitle =
            Json.decodeFromString(HiddenTitle.serializer(), json)
    }
}
