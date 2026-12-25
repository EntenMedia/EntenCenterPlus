package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter

class DocumentTypeConverter {

    // --- MIME-Typ ---

    @TypeConverter
    fun fromMimeType(mimeType: String?): String? = mimeType

    @TypeConverter
    fun toMimeType(value: String?): String? = value

    // --- Seitenliste (Liste von Seiten-Referenzen/IDs) ---

    @TypeConverter
    fun fromPageList(pages: List<String>?): String? = pages?.joinToString(",")

    @TypeConverter
    fun toPageList(value: String?): List<String>? =
        value?.split(",")?.filter { it.isNotEmpty() }?.toList()
}
