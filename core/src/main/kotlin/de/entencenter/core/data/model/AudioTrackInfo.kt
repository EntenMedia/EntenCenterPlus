package de.entencenter.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudioTrackInfo(
    @SerialName("id") val id: String,
    @SerialName("language") val language: String?,
    @SerialName("languageDisplayName") val languageDisplayName: String?,
    @SerialName("codec") val codec: String?,
    @SerialName("bitrate") val bitrate: Int?,
    @SerialName("channels") val channels: Int?,
    @SerialName("sampleRate") val sampleRate: Int?,
    @SerialName("isDefault") val isDefault: Boolean = false,
    @SerialName("selected") val selected: Boolean = false
) {
    fun withSelected(selected: Boolean): AudioTrackInfo = copy(selected = selected)
}
