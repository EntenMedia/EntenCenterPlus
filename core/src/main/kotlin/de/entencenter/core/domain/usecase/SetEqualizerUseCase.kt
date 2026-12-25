package de.entencenter.core.domain.usecase

import de.entencenter.core.data.audio.AudioEffectProcessor
import de.entencenter.core.data.audio.EqualizerSettings

class SetEqualizerUseCase(
    private val audioEffectProcessor: AudioEffectProcessor
) {

    suspend operator fun invoke(settings: EqualizerSettings) {
        audioEffectProcessor.setEqualizer(settings)
    }
}
