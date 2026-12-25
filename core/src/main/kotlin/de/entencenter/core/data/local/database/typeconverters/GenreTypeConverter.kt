package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.model.Genre
import kotlinx.serialization.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.serializer

class GenreTypeConverter {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromGenre(genre: Genre?): String? {
        return genre?.let { json.encodeToString(Genre.serializer(), it) }
    }

    @TypeConverter
    fun toGenre(jsonString: String?): Genre? {
        return if (jsonString.isNullOrBlank()) null else {
            json.decodeFromString(Genre.serializer(), jsonString)
        }
    }

    @TypeConverter
    fun fromGenreList(genres: List<Genre>?): String? {
        return genres?.let {
            json.encodeToString(ListSerializer(Genre.serializer()), it)
        }
    }

    @TypeConverter
    fun toGenreList(jsonString: String?): List<Genre>? {
        return if (jsonString.isNullOrBlank()) null else {
            json.decodeFromString(ListSerializer(Genre.serializer()), jsonString)
        }
    }
}
