package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.model.MediaMetadata
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.serializer

class MediaMetadataTypeConverter {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromMediaMetadata(metadata: MediaMetadata?): String? {
        return metadata?.let {
            json.encodeToString(MediaMetadata.serializer(), it)
        }
    }

    @TypeConverter
    fun toMediaMetadata(jsonString: String?): MediaMetadata? {
        return if (jsonString.isNullOrBlank()) null else {
            json.decodeFromString(MediaMetadata.serializer(), jsonString)
        }
    }
}
