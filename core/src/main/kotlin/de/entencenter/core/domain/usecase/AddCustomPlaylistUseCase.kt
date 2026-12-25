package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.local.dao.CustomPlaylistDao
import de.entencenter.core.data.livetv.local.model.CustomPlaylistEntity
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import javax.inject.Inject
import java.io.File

class AddCustomPlaylistUseCase @Inject constructor(
    private val customPlaylistDao: CustomPlaylistDao
) {

    data class Params(
        val name: String,
        val url: String? = null,
        val localFile: File? = null,
        val epgUrl: String? = null,
        val autoReloadIntervalMinutes: Long? = null,
        val nasId: String = "",
        val profileId: String = ""
    )

    data class Result(
        val isSuccess: Boolean,
        val playlist: CustomM3uPlaylist? = null,
        val error: String? = null
    )

    suspend fun execute(params: Params): Result {
        val name = params.name.trim()
        if (name.isEmpty()) {
            return Result(false, null, "Der Playlist-Name darf nicht leer sein.")
        }

        val hasUrl = !params.url.isNullOrBlank()
        val hasFile = params.localFile != null && params.localFile.exists()

        if (!hasUrl && !hasFile) {
            return Result(false, null, "Es muss entweder eine URL oder eine vorhandene lokale Datei angegeben werden.")
        }

        if (hasUrl && hasFile) {
            return Result(false, null, "Bitte gib entweder eine URL oder eine lokale Datei an, nicht beides gleichzeitig.")
        }

        val existing = customPlaylistDao.findByName(name)
        if (existing != null) {
            return Result(false, null, "Eine Playlist mit dem Namen '$name' existiert bereits.")
        }

        val now = System.currentTimeMillis()
        val entity = CustomPlaylistEntity(
            id = 0L,
            name = name,
            url = params.url?.trim().takeIf { it.isNotBlank() },
            localFilePath = params.localFile?.absolutePath,
            isEnabled = true,
            epgUrl = params.epgUrl?.trim().takeIf { it.isNotBlank() },
            autoReloadIntervalMinutes = params.autoReloadIntervalMinutes?.toInt() ?: 0,
            createdAt = now,
            updatedAt = now,
            nasId = params.nasId,
            profileId = params.profileId
        )

        val newId = customPlaylistDao.insertPlaylist(entity)

        val playlist = CustomM3uPlaylist(
            id = newId.toString(),
            name = name,
            url = params.url,
            localFile = params.localFile,
            isEnabled = true,
            epgUrl = entity.epgUrl,
            autoReloadIntervalMinutes = params.autoReloadIntervalMinutes,
            createdAt = now,
            updatedAt = now
        )

        return Result(true, playlist, null)
    }
}
