package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.HiddenTitleDao
import de.entencenter.core.data.model.HiddenTitle
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Singleton
class HiddenContentRepositoryImpl @Inject constructor(
    private val hiddenTitleDao: HiddenTitleDao
) : HiddenContentRepository {

    override suspend fun addHiddenTitle(hiddenTitle: HiddenTitle): Long {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.insert(hiddenTitle)
        }
    }

    override suspend fun removeHiddenTitle(profileId: String, mediaId: String): Int {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.deleteByProfileAndMedia(profileId, mediaId)
        }
    }

    override suspend fun removeHiddenTitleById(id: Long): Int {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.deleteById(id)
        }
    }

    override suspend fun isTitleHidden(profileId: String, mediaId: String): Boolean {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.findByProfileAndMedia(profileId, mediaId) != null
        }
    }

    override suspend fun getHiddenTitles(profileId: String): List<HiddenTitle> {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.findAllByProfile(profileId)
        }
    }

    override fun observeHiddenTitles(profileId: String): Flow<List<HiddenTitle>> {
        return hiddenTitleDao.findAllByProfile(profileId)
    }

    override suspend fun clearHiddenTitlesForProfile(profileId: String): Int {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.deleteAllByProfile(profileId)
        }
    }

    override suspend fun clearHiddenTitlesForNas(nasId: String): Int {
        return withContext(Dispatchers.IO) {
            hiddenTitleDao.deleteAllByProfile(nasId)
        }
    }
}
