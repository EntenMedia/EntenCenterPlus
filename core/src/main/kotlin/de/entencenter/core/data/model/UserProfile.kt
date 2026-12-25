package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Altersfreigaben gemäß FSK (Freiwillige Selbstkontrolle der Filmwirtschaft).
 * Jedes Profil besitzt eine FSK-Grenze; Inhalte dürfen nur angesehen werden,
 * wenn das Alter des Profils die Altersfreigabe des Inhalts erreicht oder überschreitet.
 */
@Serializable
enum class FskRating(
    val ageLimit: Int,
    val displayName: String
) {
    FSK_0(0, "Freigabe ab 0 Jahren"),
    FSK_6(6, "Freigabe ab 6 Jahren"),
    FSK_12(12, "Freigabe ab 12 Jahren"),
    FSK_16(16, "Freigabe ab 16 Jahren"),
    FSK_18(18, "Freigabe ab 18 Jahren");

    companion object {
        fun fromAgeLimit(ageLimit: Int): FskRating = when (ageLimit) {
            0 -> FSK_0
            6 -> FSK_6
            12 -> FSK_12
            16 -> FSK_16
            18 -> FSK_18
            else -> FSK_0
        }
    }
}

/**
 * Einstellungen eines Benutzerprofils.
 * Alle Werte haben sinnvolle Voreinstellungen. Upscaling ist standardmäßig deaktiviert,
 * da es auf schwachen TV-Geräten die Leistung beeinträchtigen kann.
 */
@Serializable
data class UserProfileSettings(
    val uiLanguage: String = "de",
    val region: String = "DE",
    val notificationsEnabled: Boolean = true,
    val seriesNotifications: Boolean = true,
    val movieStartNotifications: Boolean = true,
    val newContentNotifications: Boolean = true,
    val adminMessages: Boolean = true,
    val upscalingEnabled: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val defaultPlaybackSpeed: Float = 1.0f,
    val subtitlesEnabled: Boolean = true,
    val preferredAudioLanguage: String? = null,
    val equalizerEnabled: Boolean = false,
    val replayGainEnabled: Boolean = false,
    val crossfadeEnabled: Boolean = false,
    val sleepTimerMinutes: Int? = null,
    val endlessMixEnabled: Boolean = false,
    val preferredRecordingQuality: String? = null,
    val maxRecordingRetentionDays: Int? = null
) {
    fun toJson(): String = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): UserProfileSettings =
            Json.decodeFromString(json)
    }
}

/**
 * Datenmodell für ein Benutzerprofil mit FSK-Altersfreigabe und Einstellungen.
 *
 * Ein Profil gehört immer zu einem NAS und einem Nutzer. Kontingente und Aufnahmen
 * sind an NAS und Nutzer gekoppelt, nicht an den Haushalt. Das erste angelegte Profil
 * ist das Administratorprofil. Anmeldedaten werden nicht hier gespeichert, sondern
 * verschlüsselt über [de.entencenter.core.security.CredentialStore] referenziert.
 */
@Serializable
data class UserProfile(
    val id: String,
    val nasId: String,
    val name: String,
    val fskRating: FskRating,
    val isAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val profilePictureUrl: String? = null,
    val settings: UserProfileSettings = UserProfileSettings(),
    val lastLoginAt: Long? = null,
    val isTokenlessLoginEnabled: Boolean = true,
    val isActive: Boolean = true,
    val credentialId: String? = null
) {
    init {
        require(id.isNotBlank()) { "Profil-ID darf nicht leer sein" }
        require(nasId.isNotBlank()) { "NAS-ID darf nicht leer sein" }
        require(name.isNotBlank()) { "Profilname darf nicht leer sein" }
    }

    /**
     * Prüft, ob dieses Profil Inhalte mit der angegebenen Altersfreigabe sehen darf.
     */
    fun canViewContent(contentRating: FskRating): Boolean =
        contentRating.ageLimit <= fskRating.ageLimit

    /**
     * Gibt eine Kopie mit aktualisiertem [updatedAt] zurück.
     */
    fun touch(): UserProfile = copy(updatedAt = System.currentTimeMillis())

    /**
     * Gibt eine Kopie mit neuem Namen zurück. Eine Namensänderung migriert alle
     * zugehörigen Daten (Watchlist, Favoriten, Verlauf usw.).
     */
    fun withName(newName: String): UserProfile =
        copy(name = newName, updatedAt = System.currentTimeMillis())

    fun toJson(): String = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): UserProfile =
            Json.decodeFromString(json)

        fun createAdmin(
            id: String,
            nasId: String,
            name: String,
            fskRating: FskRating = FskRating.FSK_18,
            credentialId: String? = null
        ): UserProfile = UserProfile(
            id = id,
            nasId = nasId,
            name = name,
            fskRating = fskRating,
            isAdmin = true,
            credentialId = credentialId
        )

        fun createStandard(
            id: String,
            nasId: String,
            name: String,
            fskRating: FskRating = FskRating.FSK_0,
            credentialId: String? = null
        ): UserProfile = UserProfile(
            id = id,
            nasId = nasId,
            name = name,
            fskRating = fskRating,
            isAdmin = false,
            credentialId = credentialId
        )
    }
}
