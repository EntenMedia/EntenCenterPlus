core/src/main/kotlin/de/entencenter/core/data/audio/AudioEffectProcessor.kt
package de.entencenter.core.data.audio

class AudioEffectProcessor {

    private var crossfadeEnabled: Boolean = false
    private var crossfadeDurationMs: Long = 3000

    fun setCrossfade(enabled: Boolean, durationMs: Long) {
        crossfadeEnabled = enabled
        crossfadeDurationMs = durationMs.coerceIn(0, 30000)
    }

    fun isCrossfadeEnabled(): Boolean = crossfadeEnabled

    fun getCrossfadeDurationMs(): Long = crossfadeDurationMs
}

core/src/main/kotlin/de/entencenter/core/domain/usecase/SetCrossfadeUseCase.kt
package de.entencenter.core.domain.usecase

import de.entencenter.core.data.audio.AudioEffectProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SetCrossfadeUseCase private constructor(
    private val audioEffectProcessor: AudioEffectProcessor
) {

    data class CrossfadeConfig(
        val enabled: Boolean,
        val durationMs: Long
    ) {
        companion object {
            const val DEFAULT_DURATION_MS: Long = 3000
            const val MIN_DURATION_MS: Long = 0
            const val MAX_DURATION_MS: Long = 30000
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: SetCrossfadeUseCase? = null

        fun getInstance(audioEffectProcessor: AudioEffectProcessor): SetCrossfadeUseCase {
            return INSTANCE ?: synchronized(this) {
                SetCrossfadeUseCase(audioEffectProcessor).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    private val currentConfig = MutableStateFlow(
        CrossfadeConfig(enabled = false, durationMs = CrossfadeConfig.DEFAULT_DURATION_MS)
    )

    val config: StateFlow<CrossfadeConfig> = currentConfig.asStateFlow()

    suspend fun execute(enabled: Boolean, durationMs: Long): CrossfadeConfig {
        val config = CrossfadeConfig(
            enabled = enabled,
            durationMs = durationMs.coerceIn(
                CrossfadeConfig.MIN_DURATION_MS,
                CrossfadeConfig.MAX_DURATION_MS
            )
        )
        audioEffectProcessor.setCrossfade(config.enabled, config.durationMs)
        currentConfig.value = config
        return config
    }

    suspend fun enable(): CrossfadeConfig {
        val current = currentConfig.value
        return execute(enabled = true, durationMs = current.durationMs)
    }

    suspend fun disable(): CrossfadeConfig {
        val current = currentConfig.value
        return execute(enabled = false, durationMs = current.durationMs)
    }

    suspend fun setDuration(durationMs: Long): CrossfadeConfig {
        val current = currentConfig.value
        return execute(enabled = current.enabled, durationMs = durationMs)
    }

    suspend fun getCurrentConfig(): CrossfadeConfig = currentConfig.value
}
