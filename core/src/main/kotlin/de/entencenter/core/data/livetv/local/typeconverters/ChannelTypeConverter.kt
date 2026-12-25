package de.entencenter.core.data.livetv.local.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.StreamInfo
import kotlinx.serialization.json.Json

class ChannelTypeConverter {

    @TypeConverter
    fun streamInfoToJson(streamInfo: StreamInfo?): String? =
        streamInfo?.let { Json.encodeToString(it) }

    @TypeConverter
    fun jsonToStreamInfo(json: String?): StreamInfo? =
        json?.let { Json.decodeFromString(it) }

    @TypeConverter
    fun channelToJson(channel: Channel?): String? =
        channel?.let { Json.encodeToString(it) }

    @TypeConverter
    fun jsonToChannel(json: String?): Channel? =
        json?.let { Json.decodeFromString(it) }

    @TypeConverter
    fun stringListToJson(value: List<String>?): String? =
        value?.joinToString(",")

    @TypeConverter
    fun jsonToStringList(value: String?): List<String>? =
        value?.split(",")?.filter { it.isNotEmpty() }?.toList()
}
