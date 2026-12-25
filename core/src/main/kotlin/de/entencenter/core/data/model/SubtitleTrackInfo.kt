package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SubtitleTrackInfo(
    val id: String,
    val language: String,
    val languageName: String? = null,
    val format: String,
    val isOnline: Boolean,
    val sourceUrl: String? = null,
    val localPath: String? = null,
    val isDefault: Boolean = false,
    val mimeType: String? = null,
    val label: String? = null
) {

    fun isValid(): Boolean =
        id.isNotBlank() &&
        format.isNotBlank() &&
        (if (isOnline) sourceUrl.isNotBlank() else localPath.isNotBlank())

    override fun toString(): String {
        return buildString {
            append(label ?: languageName ?: language)
            append(" (")
            append(format)
            if (isDefault) append(", Standard")
            append(")")
        }
    }
}
