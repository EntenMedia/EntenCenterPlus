package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.Chapter
import de.entencenter.core.data.model.PlaybackItem
import de.entencenter.core.player.ChapterLoader
import de.entencenter.core.player.ExoPlayerWrapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Überspringt den Intro-Bereich des aktuell geladenen Mediums.
 *
 * Die Intro-Ende-Position wird aus den Kapiteln des Mediums oder aus den
 * Metadaten ([PlaybackItem.introEndMs]) ermittelt. Liegt die aktuelle
 * Wiedergabeposition innerhalb des Intro-Bereichs, wird an das Ende des
 * Intro gesprungen.
 */
class SkipIntroUseCase(
    private val chapterLoader: ChapterLoader,
    private val player: ExoPlayerWrapper
) {

    /**
     * Führt den Intro-Sprung durch, falls ein Intro erkannt wurde und die
     * aktuelle Position darin liegt.
     *
     * @return true, wenn gesprungen wurde; false, wenn kein Intro vorliegt oder
     *         die Wiedergabe bereits hinter dem Intro ist.
     */
    suspend fun skipIntro(): Boolean = withContext(Dispatchers.Default) {
        val currentItem = player.currentItem ?: return@withContext false
        val currentPositionMs = player.currentPositionMs

        val introEndMs = determineIntroEndMs(currentItem) ?: return@withContext false

        if (currentPositionMs < introEndMs) {
            player.seekToMs(introEndMs)
            true
        } else {
            false
        }
    }

    /**
     * Ermittelt die Intro-Ende-Position in Millisekunden für das übergebene Medium.
     *
     * Die Ermittlung erfolgt in dieser Reihenfolge:
     * 1. Kapitel mit dem Titel "Intro" – das Ende dieses Kapitels ist das Intro-Ende.
     * 2. Metadaten-Feld [PlaybackItem.introEndMs], falls größer als 0.
     * 3. Kein Intro -> null.
     */
    private fun determineIntroEndMs(item: PlaybackItem): Long? {
        val chapters = chapterLoader.loadChapters(item)
        val introChapter = chapters.firstOrNull { chapter ->
            chapter.title.equals("Intro", ignoreCase = true) ||
                chapter.title.contains("intro", ignoreCase = true)
        }
        if (introChapter != null) {
            return introChapter.endTimeMs
        }

        return item.introEndMs?.takeIf { it > 0 }
    }
}
