package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.model.FskRating

class FskRatingTypeConverter {

    @TypeConverter
    fun fromFskRating(rating: FskRating?): String? = rating?.name

    @TypeConverter
    fun toFskRating(value: String?): FskRating? = value?.let { FskRating.valueOf(it) }
}
