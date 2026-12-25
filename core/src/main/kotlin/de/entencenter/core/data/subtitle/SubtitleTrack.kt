package de.entencenter.core.data.subtitle

import kotlinx.serialization.Serializable

@Serializable
data class SubtitleTrack(
    val id: String,
    val language: String,
    val languageCode: String?,
    val format: SubtitleFormat,
    val isDefault: Boolean,
    val isExternal: Boolean,
    val sourceUrl: String?,
    val cues: List<SubtitleCue> = emptyList(),
    val loadedAt: Long = System.currentTimeMillis()
) {

    val cueCount: Int
        get() = cues.size

    val durationMs: Long
        get() = cues.maxByOrNull { it.endTimeMs }?.endTimeMs ?: 0

    fun cueAt(timeMs: Long): List<SubtitleCue> {
        return cues.filter { cue ->
            cue.startTimeMs <= timeMs && timeMs < cue.endTimeMs
        }
    }

    fun cuesInRange(startMs: Long, endMs: Long): List<SubtitleCue> {
        return cues.filter { cue ->
            cue.startTimeMs < endMs && cue.endTimeMs > startMs
        }
    }

    fun nextCueAfter(timeMs: Long): SubtitleCue? {
        return cues.filter { it.startTimeMs > timeMs }
            .minByOrNull { it.startTimeMs }
    }

    fun previousCueBefore(timeMs: Long): SubtitleCue? {
        return cues.filter { it.endTimeMs <= timeMs }
            .maxByOrNull { it.endTimeMs }
    }
}
