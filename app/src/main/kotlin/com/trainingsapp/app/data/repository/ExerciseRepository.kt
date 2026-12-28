package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface ExerciseRepository {
    fun observeActive(): Flow<List<Exercise>>
    fun observeAll(): Flow<List<Exercise>>
    suspend fun getById(id: Long): Exercise?
    suspend fun upsert(exercise: Exercise): Long
    suspend fun delete(exercise: Exercise)
    suspend fun archive(exerciseId: Long)
    suspend fun canDelete(exerciseId: Long): Boolean
}

class OfflineExerciseRepository @Inject constructor(
    private val exerciseDao: ExerciseDao,
) : ExerciseRepository {

    override fun observeActive(): Flow<List<Exercise>> =
        exerciseDao.observeActive().map { entities -> entities.map { it.asExternalModel() } }

    override fun observeAll(): Flow<List<Exercise>> =
        exerciseDao.observeAll().map { entities -> entities.map { it.asExternalModel() } }

    override suspend fun getById(id: Long): Exercise? = exerciseDao.getById(id)?.asExternalModel()

    // upsert() (REPLACE) ist nur für neue Übungen (id = 0) sicher — für eine bereits
    // referenzierte Übung würde REPLACE wegen der FK-RESTRICT-Regel crashen (siehe DAO-Kommentar).
    override suspend fun upsert(exercise: Exercise): Long {
        val entity = exercise.asEntity()
        return if (exercise.id == 0L) {
            exerciseDao.upsert(entity)
        } else {
            exerciseDao.update(entity)
            exercise.id
        }
    }

    override suspend fun delete(exercise: Exercise) = exerciseDao.delete(exercise.asEntity())

    override suspend fun archive(exerciseId: Long) = exerciseDao.archive(exerciseId)

    override suspend fun canDelete(exerciseId: Long): Boolean = !exerciseDao.isReferenced(exerciseId)
}
