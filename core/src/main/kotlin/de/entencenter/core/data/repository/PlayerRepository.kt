package de.entencenter.core.data.repository

import de.entencenter.core.data.model.PlaybackPosition
import kotlinx.coroutines.flow.Flow

interface PlayerRepository {

    // ------------------------------------------------------------------
    // Wiedergabestatus (Fortschritt, Positionen, Gesehen-Status)
    // ------------------------------------------------------------------

    /**
     * Speichert oder aktualisiert die Wiedergabeposition für ein Medium und ein Profil.
     * Gibt die Datenbank-Zeile der gespeicherten Entität zurück.
     */
    suspend fun savePlaybackPosition(position: PlaybackPosition): Long

    /**
     * Gibt die gespeicherte Wiedergabeposition für ein Medium und ein Profil zurück,
     * oder null, wenn noch keine Position gespeichert ist.
     */
    suspend fun getPlaybackPosition(profileId: String, mediaItemId: String): PlaybackPosition?

    /**
     * Beobachtet alle Wiedergabepositionen eines Profils.
     */
    fun observePlaybackPositions(profileId: String): Flow<List<PlaybackPosition>>

    /**
     * Löscht die Wiedergabeposition für ein Medium und ein Profil.
     * Gibt die Anzahl der gelöschten Zeilen zurück.
     */
    suspend fun deletePlaybackPosition(profileId: String, mediaItemId: String): Int

    /**
     * Löscht alle Wiedergabepositionen eines Profils.
     */
    suspend fun deleteAllPlaybackPositions(profileId: String): Int

    // ------------------------------------------------------------------
    // Player-Einstellungen (pro Profil)
    // ------------------------------------------------------------------

    suspend fun saveEqualizerSettings(profileId: String, settings: EqualizerSettings): Long

    suspend fun getEqualizerSettings(profileId: String): EqualizerSettings?

    suspend fun savePlaybackSpeed(profileId: String, speed: Float)

    suspend fun getPlaybackSpeed(profileId: String): Float

    suspend fun saveLastAudioTrack(profileId: String, trackId: String?, language: String?)

    suspend fun getLastAudioTrack(profileId: String): Pair<String?, String?>?

    suspend fun saveLastSubtitleTrack(
        profileId: String,
        trackId: String?,
        language: String?,
        enabled: Boolean
    )

    suspend fun getLastSubtitleTrack(profileId: String): Triple<String?, String?, Boolean>?

    suspend fun saveSleepTimerMinutes(profileId: String, minutes: Int)

    suspend fun getSleepTimerMinutes(profileId: String): Int

    suspend fun saveVideoRotationDegrees(profileId: String, degrees: Int)

    suspend fun getVideoRotationDegrees(profileId: String): Int

    suspend fun savePictureInPictureEnabled(profileId: String, enabled: Boolean)

    suspend fun isPictureInPictureEnabled(profileId: String): Boolean

    suspend fun saveCrossfadeSeconds(profileId: String, seconds: Float)

    suspend fun getCrossfadeSeconds(profileId: String): Float

    suspend fun saveReplayGainEnabled(profileId: String, enabled: Boolean)

    suspend fun isReplayGainEnabled(profileId: String): Boolean

    // ------------------------------------------------------------------
    // Verwaltung
    // ------------------------------------------------------------------

    /**
     * Löscht alle player-bezogenen Daten eines Profils (Positionen, Lesezeichen, Einstellungen).
     */
    suspend fun clearAllPlayerData(profileId: String)
}

data class EqualizerSettings(
    val enabled: Boolean = false,
    val preamp: Float = 0f,
    val bandLevels: List<Float> = List(7) { 0f },
    val preset: String = "Normal"
)
