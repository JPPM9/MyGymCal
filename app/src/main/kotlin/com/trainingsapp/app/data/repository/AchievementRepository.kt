package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.UnlockedAchievementDao
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.model.UnlockedAchievement
import com.trainingsapp.app.data.model.mapper.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface AchievementRepository {
    fun observeUnlocked(): Flow<List<UnlockedAchievement>>
    suspend fun getUnlockedIds(): Set<String>
    suspend fun unlockAll(achievementIds: List<String>)
    suspend fun lockAll(achievementIds: List<String>)
}

class OfflineAchievementRepository @Inject constructor(
    private val unlockedAchievementDao: UnlockedAchievementDao,
) : AchievementRepository {

    override fun observeUnlocked(): Flow<List<UnlockedAchievement>> =
        unlockedAchievementDao.observeAll().map { entities -> entities.map { it.asExternalModel() } }

    override suspend fun getUnlockedIds(): Set<String> = unlockedAchievementDao.getUnlockedIds().toSet()

    override suspend fun unlockAll(achievementIds: List<String>) {
        unlockedAchievementDao.insertAll(achievementIds.map { UnlockedAchievementEntity(achievementId = it) })
    }

    override suspend fun lockAll(achievementIds: List<String>) {
        if (achievementIds.isNotEmpty()) unlockedAchievementDao.deleteByIds(achievementIds)
    }
}
