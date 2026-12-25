package de.entencenter.core.player

import de.entencenter.core.data.model.Chapter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Quelle eines erkannten Intro-Segments.
 */
enum class IntroSource {
    CHAPTER, HEURISTIC, NONE
}

/**
 * Erkanntes Intro-Segment mit Zeitintervall, Konfidenz und Herkunft.
 */
data class IntroSegment(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val confidence: Float,
    val source: IntroSource
)

/**
 * Konfiguration für die Intro-Erkennung und den Überspring-Button.
 */
data class IntroSkipConfig(
    val enabled: Boolean = true,
    val minIntroDurationMs: Long = 3_000,
    val maxIntroDurationMs: Long = 300_000,
    val showSkipButtonBeforeEndMs: Long = 4_000,
    val skipOffsetMs: Long = 0
)

/**
 * Erkennt Intro-Bereiche basierend auf Kapiteln und Metadaten und bietet
 * eine Funktion zum Überspringen an.
 *
 * Die Erkennung erfolgt rein clientseitig anhand der Kapitel der aktuellen
 * Wiedergabe. Es werden keine externen Dienste kontaktiert.
 */
class IntroSkipDetector private constructor(
    private val chapters: List<Chapter>,
    private val config: IntroSkipConfig
) {

    constructor(chapters: List<Chapter>) : this(chapters, IntroSkipConfig())

    constructor() : this(emptyList(), IntroSkipConfig())

    private val _isInIntro = MutableStateFlow(false)
    val isInIntro: StateFlow<Boolean> = _isInIntro

    private val _currentIntro = MutableStateFlow<IntroSegment?>(null)
    val currentIntro: StateFlow<IntroSegment?> = _currentIntro

    private val detectedIntro: IntroSegment? = detectIntro(chapters, config)

    private var lastPositionMs: Long = 0

    /**
     * Aktualisiert die aktuelle Wiedergabeposition und den Intro-Status.
     */
    fun updatePosition(positionMs: Long) {
        lastPositionMs = positionMs
        val inIntro = isIntroPosition(positionMs)
        _isInIntro.value = inIntro
        _currentIntro.value = if (inIntro) detectedIntro else null
    }

    /**
     * Gibt zurück, ob sich die angegebene Position innerhalb des erkannten Intros befindet.
     */
    fun isIntroPosition(positionMs: Long): Boolean {
        if (!config.enabled || detectedIntro == null) return false
        return positionMs in detectedIntro!!.startTimeMs..detectedIntro!!.endTimeMs
    }

    /**
     * Gibt die Zielposition zurück, zu der gesprungen werden soll, wenn das Intro
     * an der angegebenen Position übersprungen wird. Gibt null zurück, wenn kein
     * Intro vorliegt oder die Position nicht im Intro liegt.
     */
    fun getSkipTarget(positionMs: Long): Long? {
        if (!config.enabled || detectedIntro == null) return null
        if (positionMs !in detectedIntro!!.startTimeMs..detectedIntro!!.endTimeMs) return null
        return detectedIntro!!.endTimeMs + config.skipOffsetMs
    }

    /**
     * Führt den Intro-Sprung für die zuletzt übermittelte Position durch und gibt
     * die Zielposition zurück. Der Aufrufer ist verantwortlich für den tatsächlichen
     * Seek im Player.
     */
    fun skipIntro(): Long? = getSkipTarget(lastPositionMs)

    /**
     * Gibt zurück, ob an der angegebenen Position der Überspring-Button angezeigt
     werden soll. Der Button wird eingeblendet, wenn sich die Position im Intro
     befindet und das Ende des Intros noch nicht erreicht ist.
     */
    fun shouldShowSkipButton(positionMs: Long): Boolean {
        if (!config.enabled || detectedIntro == null) return false
        if (positionMs !in detectedIntro!!.startTimeMs..detectedIntro!!.endTimeMs) return false
        return positionMs < detectedIntro!!.endTimeMs - 1_000
    }

    companion object {
        private val INTRO_KEYWORDS = listOf(
            "intro", "vorspann", "opening", "titel", "title", "theme", "lied", "song",
            "opening theme", "vorspanntitel"
        )

        /**
         * Erkennt ein Intro-Segment aus einer Liste von Kapiteln.
         *
         * Erkennungsregeln:
         * 1. Kapitel mit Intro-ähnlichem Titel (erste Treffer gewinnt).
         * 2. Erstes Kapitel, wenn es kurz ist und am Anfang liegt (Heuristik).
         * 3. Kein Intro, wenn kein passendes Kapitel gefunden wird.
         */
        fun detectIntro(chapters: List<Chapter>, config: IntroSkipConfig): IntroSegment? {
            if (!config.enabled || chapters.isEmpty()) return null

            val sorted = chapters.sortedBy { it.startTimeMs }

            // Regel 1: Kapitel mit Intro-ähnlichem Titel
            for (chapter in sorted) {
                val titleLower = chapter.title.lowercase()
                if (INTRO_KEYWORDS.any { titleLower.contains(it) }) {
                    val endTime = chapterEndTime(chapter, sorted)
                    val duration = endTime - chapter.startTimeMs
                    if (duration >= config.minIntroDurationMs && duration <= config.maxIntroDurationMs) {
                        return IntroSegment(
                            startTimeMs = chapter.startTimeMs,
                            endTimeMs = endTime,
                            confidence = 0.9f,
                            source = IntroSource.CHAPTER
                        )
                    }
                }
            }

            // Regel 2: Heuristik – erstes Kapitel innerhalb der ersten 10 Minuten,
            // nicht zu kurz und nicht zu lang.
            val first = sorted.first()
            if (first.startTimeMs < 600_000) {
                val endTime = chapterEndTime(first, sorted)
                val duration = endTime - first.startTimeMs
                if (duration >= config.minIntroDurationMs && duration <= config.maxIntroDurationMs) {
                    return IntroSegment(
                        startTimeMs = first.startTimeMs,
                        endTimeMs = endTime,
                        confidence = 0.5f,
                        source = IntroSource.HEURISTIC
                    )
                }
            }

            return null
        }

        private fun chapterEndTime(chapter: Chapter, all: List<Chapter>): Long {
            val index = all.indexOfFirst { c ->
                c.startTimeMs == chapter.startTimeMs && c.title == chapter.title
            }
            return if (index + 1 < all.size) {
                all[index + 1].startTimeMs
            } else {
                chapter.startTimeMs + 120_000
            }
        }
    }
}
