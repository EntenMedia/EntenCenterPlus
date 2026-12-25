package de.entencenter.core.data.audio

import kotlinx.serialization.Serializable

object EqualizerBands {
    const val BAND_1_HZ = 60
    const val BAND_2_HZ = 120
    const val BAND_3_HZ = 230
    const val BAND_4_HZ = 910
    const val BAND_5_HZ = 3600
    const val BAND_6_HZ = 4800
    const val BAND_7_HZ = 14000

    val all: List<Int> = listOf(
        BAND_1_HZ,
        BAND_2_HZ,
        BAND_3_HZ,
        BAND_4_HZ,
        BAND_5_HZ,
        BAND_6_HZ,
        BAND_7_HZ
    )
}

@Serializable
data class EqualizerBandGain(
    val frequencyHz: Int,
    val gainDb: Float
) {
    companion object {
        const val MIN_GAIN_DB = -12f
        const val MAX_GAIN_DB = 12f
        const val DEFAULT_GAIN_DB = 0f

        fun clamp(gainDb: Float): Float = gainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
    }
}

@Serializable
enum class EqualizerPresetType {
    NORMAL,
    BASS_BOOST,
    TREBLE_BOOST,
    VOCAL,
    CLASSICAL,
    ROCK,
    JAZZ,
    FLAT,
    CUSTOM
}

@Serializable
data class EqualizerSettings(
    val id: String,
    val name: String,
    val isEnabled: Boolean,
    val preampGainDb: Float,
    val bandGains: Map<Int, Float>,
    val presetType: EqualizerPresetType,
    val createdAt: Long,
    val updatedAt: Long
) {
    companion object {
        const val DEFAULT_PREAMP_DB = 0f
        const val MIN_PREAMP_DB = -12f
        const val MAX_PREAMP_DB = 12f

        fun defaultSettings(id: String = "default", name: String = "Standard"): EqualizerSettings {
            return EqualizerSettings(
                id = id,
                name = name,
                isEnabled = false,
                preampGainDb = DEFAULT_PREAMP_DB,
                bandGains = EqualizerBands.all.associateWith { EqualizerBandGain.DEFAULT_GAIN_DB },
                presetType = EqualizerPresetType.NORMAL,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }

        fun preset(
            presetType: EqualizerPresetType,
            id: String,
            name: String
        ): EqualizerSettings {
            val gains = when (presetType) {
                EqualizerPresetType.BASS_BOOST -> mapOf(
                    EqualizerBands.BAND_1_HZ to 6f,
                    EqualizerBands.BAND_2_HZ to 4f,
                    EqualizerBands.BAND_3_HZ to 2f,
                    EqualizerBands.BAND_4_HZ to 0f,
                    EqualizerBands.BAND_5_HZ to -2f,
                    EqualizerBands.BAND_6_HZ to -4f,
                    EqualizerBands.BAND_7_HZ to -6f
                )
                EqualizerPresetType.TREBLE_BOOST -> mapOf(
                    EqualizerBands.BAND_1_HZ to -6f,
                    EqualizerBands.BAND_2_HZ to -4f,
                    EqualizerBands.BAND_3_HZ to -2f,
                    EqualizerBands.BAND_4_HZ to 0f,
                    EqualizerBands.BAND_5_HZ to 2f,
                    EqualizerBands.BAND_6_HZ to 4f,
                    EqualizerBands.BAND_7_HZ to 6f
                )
                EqualizerPresetType.VOCAL -> mapOf(
                    EqualizerBands.BAND_1_HZ to -4f,
                    EqualizerBands.BAND_2_HZ to -2f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to 3f,
                    EqualizerBands.BAND_5_HZ to 2f,
                    EqualizerBands.BAND_6_HZ to 0f,
                    EqualizerBands.BAND_7_HZ to -2f
                )
                EqualizerPresetType.CLASSICAL -> mapOf(
                    EqualizerBands.BAND_1_HZ to 0f,
                    EqualizerBands.BAND_2_HZ to 0f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to 0f,
                    EqualizerBands.BAND_5_HZ to 0f,
                    EqualizerBands.BAND_6_HZ to 0f,
                    EqualizerBands.BAND_7_HZ to 0f
                )
                EqualizerPresetType.ROCK -> mapOf(
                    EqualizerBands.BAND_1_HZ to 4f,
                    EqualizerBands.BAND_2_HZ to 2f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to -1f,
                    EqualizerBands.BAND_5_HZ to 2f,
                    EqualizerBands.BAND_6_HZ to 3f,
                    EqualizerBands.BAND_7_HZ to 2f
                )
                EqualizerPresetType.JAZZ -> mapOf(
                    EqualizerBands.BAND_1_HZ to 2f,
                    EqualizerBands.BAND_2_HZ to 1f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to 1f,
                    EqualizerBands.BAND_5_HZ to 0f,
                    EqualizerBands.BAND_6_HZ to -1f,
                    EqualizerBands.BAND_7_HZ to -2f
                )
                EqualizerPresetType.FLAT -> mapOf(
                    EqualizerBands.BAND_1_HZ to 0f,
                    EqualizerBands.BAND_2_HZ to 0f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to 0f,
                    EqualizerBands.BAND_5_HZ to 0f,
                    EqualizerBands.BAND_6_HZ to 0f,
                    EqualizerBands.BAND_7_HZ to 0f
                )
                EqualizerPresetType.CUSTOM, EqualizerPresetType.NORMAL -> mapOf(
                    EqualizerBands.BAND_1_HZ to 0f,
                    EqualizerBands.BAND_2_HZ to 0f,
                    EqualizerBands.BAND_3_HZ to 0f,
                    EqualizerBands.BAND_4_HZ to 0f,
                    EqualizerBands.BAND_5_HZ to 0f,
                    EqualizerBands.BAND_6_HZ to 0f,
                    EqualizerBands.BAND_7_HZ to 0f
                )
            }
            return EqualizerSettings(
                id = id,
                name = name,
                isEnabled = presetType != EqualizerPresetType.NORMAL,
                preampGainDb = DEFAULT_PREAMP_DB,
                bandGains = gains,
                presetType = presetType,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }

        fun clampPreamp(preampDb: Float): Float = preampDb.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB)

        fun clampBandGain(gainDb: Float): Float = gainDb.coerceIn(
            EqualizerBandGain.MIN_GAIN_DB,
            EqualizerBandGain.MAX_GAIN_DB
        )
    }

    fun withBandGain(frequencyHz: Int, gainDb: Float): EqualizerSettings {
        return copy(
            bandGains = bandGains + (frequencyHz to EqualizerBandGain.clamp(gainDb)),
            presetType = EqualizerPresetType.CUSTOM,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun withPreampGain(preampDb: Float): EqualizerSettings {
        return copy(
            preampGainDb = clampPreamp(preampDb),
            presetType = EqualizerPresetType.CUSTOM,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun withEnabled(enabled: Boolean): EqualizerSettings {
        return copy(
            isEnabled = enabled,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun withPreset(presetType: EqualizerPresetType): EqualizerSettings {
        return when (presetType) {
            EqualizerPresetType.CUSTOM -> this
            else -> EqualizerSettings.preset(presetType, id, name)
                .copy(isEnabled = true, updatedAt = System.currentTimeMillis())
        }
    }

    fun gainForBand(frequencyHz: Int): Float {
        return bandGains[frequencyHz] ?: EqualizerBandGain.DEFAULT_GAIN_DB
    }

    fun isFlat(): Boolean {
        return preampGainDb == 0f && bandGains.all { it.value == 0f }
    }
}
