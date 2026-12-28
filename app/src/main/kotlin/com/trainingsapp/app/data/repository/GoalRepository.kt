package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.GoalDao
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

interface GoalRepository {
    fun observeActive(): Flow<List<Goal>>
    suspend fun getById(id: Long): Goal?
    suspend fun upsert(goal: Goal): Long
    suspend fun updateManualProgress(goalId: Long, aktuellerWert: Double)
    suspend fun archive(goalId: Long)
    suspend fun delete(goal: Goal)
}

class OfflineGoalRepository @Inject constructor(
    private val goalDao: GoalDao,
) : GoalRepository {

    override fun observeActive(): Flow<List<Goal>> =
        goalDao.observeActive().map { entities -> entities.map { it.asExternalModel() } }

    override suspend fun getById(id: Long): Goal? = goalDao.getById(id)?.asExternalModel()

    override suspend fun upsert(goal: Goal): Long =
        goalDao.upsert(goal.copy(aktualisiertAm = Instant.now()).asEntity())

    override suspend fun updateManualProgress(goalId: Long, aktuellerWert: Double) {
        val goal = goalDao.getById(goalId) ?: return
        goalDao.upsert(goal.copy(aktuellerWertManuell = aktuellerWert, aktualisiertAm = Instant.now()))
    }

    override suspend fun archive(goalId: Long) = goalDao.archive(goalId)

    override suspend fun delete(goal: Goal) = goalDao.delete(goal.asEntity())
}
