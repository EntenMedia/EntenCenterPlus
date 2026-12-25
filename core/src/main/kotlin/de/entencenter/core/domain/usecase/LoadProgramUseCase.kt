package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.repository.EpgRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/**
 * Ein Programm-Eintrag ergänzt um den aktuellen zeitlichen Fortschritt (0.0 bis 1.0).
 */
data class ProgramWithProgress(
    val program: Program,
    val progress: Float
)

/**
 * Ergebnis des [LoadProgramUseCase]: aktuell laufende Sendung und kommende Sendungen
 * für einen bestimmten Sender, jeweils mit berechnetem Fortschritt.
 */
data class ProgramSchedule(
    val channelId: String,
    val current: ProgramWithProgress?,
    val upcoming: List<ProgramWithProgress>
)

/**
 * UseCase zum Abruf des aktuellen und kommenden Programms für einen Sender.
 *
 * Berechnet für jede Sendung den zeitlichen Fortschritt (0.0 bis 1.0) basierend auf
 * der aktuellen Uhrzeit, Startzeit und Endzeit der Sendung.
 */
class LoadProgramUseCase @Inject constructor(
    private val epgRepository: EpgRepository
) {

    /**
     * Liefert den aktuellen und kommenden Programmablauf für den angegebenen Sender.
     *
     * @param channelId eindeutige ID des Senders
     * @param upcomingLimit maximale Anzahl kommender Sendungen (Standard 5)
     */
    fun execute(channelId: String, upcomingLimit: Int = 5): Flow<ProgramSchedule> {
        return epgRepository.getProgramsForChannel(channelId).map { programs ->
            val now = Instant.now().toEpochMilli()
            val sorted = programs.sortedBy { it.startTime }
            val current = sorted.firstOrNull { it.startTime <= now && it.endTime > now }
                ?.let { enrichWithProgress(it, now) }
            val upcoming = sorted
                .filter { it.startTime > now }
                .take(upcomingLimit)
                .map { enrichWithProgress(it, now) }
            ProgramSchedule(
                channelId = channelId,
                current = current,
                upcoming = upcoming
            )
        }
    }

    /**
     * Liefert nur das aktuell laufende Programm für den Sender.
     */
    fun executeCurrent(channelId: String): Flow<ProgramWithProgress?> {
        val now = Instant.now().toEpochMilli()
        return epgRepository.getProgramsForChannel(channelId).map { programs ->
            programs.firstOrNull { it.startTime <= now && it.endTime > now }
                ?.let { enrichWithProgress(it, now) }
        }
    }

    private fun enrichWithProgress(program: Program, now: Long): ProgramWithProgress {
        val progress = when {
            now <= program.startTime -> 0.0f
            now >= program.endTime -> 1.0f
            else -> {
                val total = (program.endTime - program.startTime).toFloat()
                val elapsed = (now - program.startTime).toFloat()
                if (total <= 0f) 0.0f else (elapsed / total).coerceIn(0.0f, 1.0f)
            }
        }
        return ProgramWithProgress(program = program, progress = progress)
    }
}
