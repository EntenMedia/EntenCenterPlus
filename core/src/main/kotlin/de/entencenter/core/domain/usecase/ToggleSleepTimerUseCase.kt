package de.entencenter.core.domain.usecase

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

data class SleepTimerState(
    val isActive: Boolean,
    val remainingSeconds: Long
)

interface SleepTimerRepository {
    val currentState: StateFlow<SleepTimerState>

    suspend fun toggleTimer(durationSeconds: Long, enableSmartHome: Boolean): SleepTimerState

    suspend fun stopTimer()
}

interface SmartHomeSleepTimerIntegration {
    fun activateSleepMode()
    fun deactivateSleepMode()
}

class ToggleSleepTimerUseCase private constructor(
    private val context: Context,
    private val repository: SleepTimerRepository,
    private val smartHomeIntegration: SmartHomeSleepTimerIntegration?
) {

    companion object {
        @Volatile
        private var INSTANCE: ToggleSleepTimerUseCase? = null

        fun getInstance(
            context: Context,
            repository: SleepTimerRepository,
            smartHomeIntegration: SmartHomeSleepTimerIntegration? = null
        ): ToggleSleepTimerUseCase {
            return INSTANCE ?: synchronized(this) {
                val instance = ToggleSleepTimerUseCase(context.applicationContext, repository, smartHomeIntegration)
                INSTANCE = instance
                instance
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    data class Result(
        val isActive: Boolean,
        val remainingSeconds: Long,
        val message: String
    )

    /**
     * Startet oder stoppt den Einschlaf-Timer.
     *
     * @param durationSeconds Laufzeit in Sekunden. Muss größer als 0 sein, um den Timer zu starten.
     * @param enableSmartHome Ob eine optionale Smart-Home-Aktion ausgeführt werden soll.
     * @return Das Ergebnis des Umschaltvorgangs.
     */
    suspend fun execute(durationSeconds: Long, enableSmartHome: Boolean): Result {
        return withContext(Dispatchers.Default) {
            val duration = durationSeconds.coerceAtLeast(0)
            val shouldActivate = duration > 0

            val newState = repository.toggleTimer(duration, enableSmartHome)

            if (shouldActivate) {
                if (enableSmartHome) {
                    smartHomeIntegration?.activateSleepMode()
                }
            } else {
                if (enableSmartHome) {
                    smartHomeIntegration?.deactivateSleepMode()
                }
            }

            val isActive = newState.isActive
            val remaining = newState.remainingSeconds

            val message = buildString {
                append(if (isActive) "Einschlaf-Timer aktiv" else "Einschlaf-Timer gestoppt")
                if (isActive && remaining > 0) {
                    append(" (${formatRemaining(remaining)})")
                }
            }

            Result(isActive, remaining, message)
        }
    }

    /**
     * Stoppt den Einschlaf-Timer sofort.
     */
    suspend fun stop(): Result {
        return withContext(Dispatchers.Default) {
            repository.stopTimer()
            smartHomeIntegration?.deactivateSleepMode()

            val state = repository.currentState.value
            Result(false, state.remainingSeconds, "Einschlaf-Timer gestoppt")
        }
    }

    private fun formatRemaining(seconds: Long): String {
        val totalSeconds = seconds.coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return when {
            hours > 0 -> "$hours Std $minutes Min $secs Sek"
            minutes > 0 -> "$minutes Min $secs Sek"
            else -> "$secs Sek"
        }
    }
}
