package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SlideshowSettings(
    val id: String = java.util.UUID.randomUUID().toString(),
    val intervalSeconds: Int = 5,
    val transition: SlideshowTransition = SlideshowTransition.FADE,
    val isLoopEnabled: Boolean = true,
    val isShuffleEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {

    fun withInterval(seconds: Int): SlideshowSettings =
        copy(intervalSeconds = seconds.coerceIn(1, 3600), updatedAt = System.currentTimeMillis())

    fun withTransition(transition: SlideshowTransition): SlideshowSettings =
        copy(transition = transition, updatedAt = System.currentTimeMillis())

    fun withLoop(enabled: Boolean): SlideshowSettings =
        copy(isLoopEnabled = enabled, updatedAt = System.currentTimeMillis())

    fun withShuffle(enabled: Boolean): SlideshowSettings =
        copy(isShuffleEnabled = enabled, updatedAt = System.currentTimeMillis())
}

enum class SlideshowTransition {
    FADE,
    SLIDE,
    NONE
}
