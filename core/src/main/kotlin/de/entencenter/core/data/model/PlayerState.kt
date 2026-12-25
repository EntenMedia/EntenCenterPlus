package de.entencenter.core.data.model

/**
 * Der aktuelle Wiedergabestatus des internen Media3-Players.
 *
 * Alle Zeitangaben sind in Millisekunden, sofern nicht anders angegeben.
 */
data class PlayerState(

    /** Aktuell geladenes Medium, oder null wenn nichts geladen ist. */
    val item: PlaybackItem? = null,

    /** Aktuelle Wiedergabeposition in Millisekunden. */
    val positionMs: Long = 0,

    /** Gesamtdauer des Mediums in Millisekunden, -1 wenn unbekannt. */
    val durationMs: Long = -1,

    /** Gebufferte Position in Millisekunden. */
    val bufferedPositionMs: Long = 0,

    /** Pufferstand in Prozent (0.0 bis 100.0). */
    val bufferedPercentage: Float = 0f,

    /** Aktuelle Wiedergabegeschwindigkeit (1.0 = Normal). */
    val playbackSpeed: Float = 1.0f,

    /** Aktueller Player-Zustand. */
    val status: Status = Status.IDLE,

    /** Verfügbare Tonspuren. */
    val audioTracks: List<AudioTrackInfo> = emptyList(),

    /** Verfügbare Untertitelspuren. */
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList(),

    /** Index der aktiven Tonspur in [audioTracks], oder null. */
    val activeAudioTrackIndex: Int? = null,

    /** Index der aktiven Untertitelspur in [subtitleTracks], oder null (ausgeblendet). */
    val activeSubtitleTrackIndex: Int? = null,

    /** Kapitel des aktuellen Mediums. */
    val chapters: List<Chapter> = emptyList(),

    /** Gesetzte Szenen-Lesezeichen. */
    val bookmarks: List<Bookmark> = emptyList(),

    /** DRM-Konfiguration, falls das Medium DRM-geschützt ist. */
    val drmConfig: DrmConfig? = null,

    /** Aktueller DRM-Sitzungsstatus. */
    val drmStatus: DrmStatus = DrmStatus.NONE,

    /** Letzter Fehler, falls [status] = [Status.ERROR]. */
    val error: String? = null,

    /** Zeitstempel der letzten Aktualisierung (Unix-Millisekunden). */
    val updatedAt: Long = System.currentTimeMillis()
) {

    /** Gibt zurück, ob gerade wiedergegeben wird (nicht pausiert, nicht idle, nicht ended). */
    val isPlaying: Boolean
        get() = status == Status.PLAYING

    /** Gibt zurück, ob die Wiedergabe beendet ist. */
    val isEnded: Boolean
        get() = status == Status.ENDED

    /** Gibt zurück, ob ein Fehler vorliegt. */
    val hasError: Boolean
        get() = status == Status.ERROR

    /** Restliche Spielzeit in Millisekunden, oder -1 wenn unbekannt. */
    val remainingMs: Long
        get() = if (durationMs > 0) durationMs - positionMs else -1

    /** Fortschritt in Prozent (0.0 bis 100.0). */
    val progressPercentage: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs) * 100f else 0f

    /** Kopie mit aktualisierter Position und Zeitstempel. */
    fun withPosition(positionMs: Long): PlayerState =
        copy(positionMs = positionMs, updatedAt = System.currentTimeMillis())

    /** Kopie mit aktualisiertem Status und Zeitstempel. */
    fun withStatus(status: Status): PlayerState =
        copy(status = status, updatedAt = System.currentTimeMillis())

    /** Kopie mit aktualisierter Geschwindigkeit. */
    fun withSpeed(playbackSpeed: Float): PlayerState =
        copy(playbackSpeed = playbackSpeed, updatedAt = System.currentTimeMillis())
}

/**
 * Mögliche Zustände des Players.
 */
enum class Status {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

/**
 * Status der DRM-Sitzung.
 */
sealed class DrmStatus {

    object NONE : DrmStatus()

    object LOADING : DrmStatus()

    object READY : DrmStatus()

    data class Error(val message: String) : DrmStatus()

    object EXPIRED : DrmStatus()
}
