package de.entencenter.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Chapter(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("timestamp_ms") val timestampMs: Long,
    @SerialName("end_time_ms") val endTimeMs: Long? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null
) {
    val startTimeMs: Long get() = timestampMs

    val durationMs: Long
        get() = endTimeMs?.let { it - timestampMs } ?: 0L
}
