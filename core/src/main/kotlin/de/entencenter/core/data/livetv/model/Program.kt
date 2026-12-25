package de.entencenter.core.data.livetv.model

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class Program(
    val id: String,
    val channelId: String,
    val epgId: String?,
    val title: String,
    val description: String?,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val category: String?,
    val progressPercent: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
) {

    val durationMs: Long
        get() = endTimeMs - startTimeMs

    val isRunning: Boolean
        get() {
            val now = System.currentTimeMillis()
            return now >= startTimeMs && now < endTimeMs
        }

    val isFinished: Boolean
        get() = System.currentTimeMillis() >= endTimeMs

    fun progressAt(nowMs: Long): Int {
        return if (durationMs <= 0) 0 else {
            val elapsed = nowMs - startTimeMs
            (elapsed * 100 / durationMs).toInt().coerceIn(0, 100)
        }
    }

    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Long {
        return (endTimeMs - nowMs).coerceAtLeast(0) / 1000
    }

    companion object {
        fun fromInstants(
            id: String,
            channelId: String,
            epgId: String?,
            title: String,
            description: String?,
            startTime: Instant,
            endTime: Instant,
            category: String?,
            progressPercent: Int = 0,
            updatedAt: Instant = Instant.now()
        ): Program {
            return Program(
                id = id,
                channelId = channelId,
                epgId = epgId,
                title = title,
                description = description,
                startTimeMs = startTime.toEpochMilli(),
                endTimeMs = endTime.toEpochMilli(),
                category = category,
                progressPercent = progressPercent,
                updatedAtMs = updatedAt.toEpochMilli()
            )
        }
    }
}
