package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.model.MediaType
import java.util.Date

/**
 * TypeConverter für die Room-Datenbank [de.entencenter.core.data.local.database.MediaDatabase].
 *
 * Wandelt zwischen den in den Entities verwendeten Java/Kotlin-Typen und den von Room
 * unterstützten Spaltentypen um:
 * - [Date] <-> [Long] (Millisekunden seit der Unix-Epoche)
 * - [List]-[String] <-> [String] (kommagetrennt)
 * - [MediaType] (Enum) <-> [String] (Name des Enum-Konstanten)
 */
class MediaTypeConverters {

    // --- Datum ---

    @TypeConverter
    fun fromTimestamp(millis: Long?): Date? = millis?.let { Date(it) }

    @TypeConverter
    fun toTimestamp(date: Date?): Long? = date?.time

    // --- Listen ---

    @TypeConverter
    fun fromStringList(value: String?): List<String>? =
        value?.split(",")?.filter { it.isNotEmpty() }?.toList()

    @TypeConverter
    fun toStringList(list: List<String>?): String? = list?.joinToString(",")

    // --- Enums ---

    @TypeConverter
    fun fromMediaType(name: String?): MediaType? = name?.let { MediaType.valueOf(it) }

    @TypeConverter
    fun toMediaType(mediaType: MediaType?): String? = mediaType?.name
}
