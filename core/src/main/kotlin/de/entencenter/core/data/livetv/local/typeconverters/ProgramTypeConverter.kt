package de.entencenter.core.data.livetv.local.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.livetv.local.model.ProgramEntity
import de.entencenter.core.data.livetv.model.Program

class ProgramTypeConverter {

    @TypeConverter
    fun fromProgramEntity(entity: ProgramEntity): Program {
        return Program(
            id = entity.id,
            channelId = entity.channelId,
            title = entity.title,
            description = entity.description,
            startTimeMs = entity.startTime,
            endTimeMs = entity.endTime,
            progress = entity.progress,
            category = entity.category,
            providerId = entity.providerId,
            epgId = entity.epgId
        )
    }

    @TypeConverter
    fun toProgramEntity(program: Program): ProgramEntity {
        return ProgramEntity(
            id = program.id,
            channelId = program.channelId,
            title = program.title,
            description = program.description,
            startTime = program.startTimeMs,
            endTime = program.endTimeMs,
            progress = program.progress,
            category = program.category,
            providerId = program.providerId,
            epgId = program.epgId
        )
    }
}
