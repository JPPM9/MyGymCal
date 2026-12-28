package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.model.PlanExerciseSummary
import androidx.room.withTransaction
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.data.local.dao.PlanExerciseDao
import com.trainingsapp.app.data.local.dao.TrainingPlanDao
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingPlanDetail
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import com.trainingsapp.app.domain.plans.PlanArchiv
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

interface TrainingPlanRepository {
    fun observeActivePlans(): Flow<List<TrainingPlan>>
    fun observeArchivedPlans(): Flow<List<TrainingPlan>>
    /** Archivierte Pläne verschwinden aus Liste und Start, ihre Trainings bleiben in der Historie. */
    suspend fun archivieren(planIds: List<Long>)
    suspend fun wiederherstellen(planId: Long)
    /** Satz- und Pausenvorgaben aller Pläne (auch archivierter), nach Plan-ID. */
    fun observePlanExerciseSummaries(): Flow<Map<Long, List<PlanExerciseSummary>>>
    fun observePlanDetail(planId: Long): Flow<TrainingPlanDetail?>
    suspend fun getPlan(planId: Long): TrainingPlan?
    suspend fun upsertPlan(plan: TrainingPlan): Long
    suspend fun deletePlan(plan: TrainingPlan)
    suspend fun duplicatePlan(planId: Long): Long
    suspend fun savePlanExercises(planId: Long, exercises: List<PlanExercise>)
    suspend fun speicherePlanKomplett(
        plan: TrainingPlan,
        exercises: List<PlanExercise>,
        altePlaeneArchivieren: Boolean = false,
    ): Long
    suspend fun <T> inTransaktion(block: suspend () -> T): T

    /** Siehe [com.trainingsapp.app.data.local.dao.PlanExerciseDao.aendereZielSaetze]. */
    suspend fun aendereZielSaetze(planId: Long, exerciseId: Long, vorher: Int, nachher: Int): Int
}

class OfflineTrainingPlanRepository @Inject constructor(
    private val database: AppDatabase,
    private val trainingPlanDao: TrainingPlanDao,
    private val planExerciseDao: PlanExerciseDao,
    private val exerciseDao: ExerciseDao,
) : TrainingPlanRepository {

    override fun observeActivePlans(): Flow<List<TrainingPlan>> =
        trainingPlanDao.observeActive().map { entities -> entities.map { it.asExternalModel() } }

    override fun observeArchivedPlans(): Flow<List<TrainingPlan>> =
        trainingPlanDao.observeArchived().map { entities -> entities.map { it.asExternalModel() } }

    override suspend fun archivieren(planIds: List<Long>) {
        if (planIds.isNotEmpty()) trainingPlanDao.setArchiviert(planIds, archiviert = true)
    }

    override suspend fun wiederherstellen(planId: Long) = trainingPlanDao.setArchiviert(listOf(planId), archiviert = false)

    override fun observePlanExerciseSummaries(): Flow<Map<Long, List<PlanExerciseSummary>>> =
        planExerciseDao.observeAll().map { entities ->
            entities.groupBy({ it.planId }) { PlanExerciseSummary(it.exerciseId, it.zielSaetze, it.pausenSekunden) }
        }

    override fun observePlanDetail(planId: Long): Flow<TrainingPlanDetail?> =
        combine(
            trainingPlanDao.observeById(planId),
            planExerciseDao.observeForPlan(planId),
        ) { planEntity, planExerciseEntities -> planEntity to planExerciseEntities }
            .map { (planEntity, planExerciseEntities) ->
                if (planEntity == null) return@map null
                val exercisesById = exerciseDao.getByIds(planExerciseEntities.map { it.exerciseId })
                    .associateBy { it.id }
                val planExercises = planExerciseEntities.mapNotNull { planExerciseEntity ->
                    exercisesById[planExerciseEntity.exerciseId]?.let { exerciseEntity ->
                        planExerciseEntity.asExternalModel(exerciseEntity.asExternalModel())
                    }
                }
                TrainingPlanDetail(planEntity.asExternalModel(), planExercises)
            }

    override suspend fun getPlan(planId: Long): TrainingPlan? = trainingPlanDao.getById(planId)?.asExternalModel()

    // upsert() (REPLACE) ist nur für neue Pläne (id = 0) sicher — für einen existierenden Plan
    // würde REPLACE per FK-CASCADE alle plan_exercises-Zeilen löschen (siehe DAO-Kommentar).
    override suspend fun upsertPlan(plan: TrainingPlan): Long {
        val entity = plan.copy(aktualisiertAm = Instant.now()).asEntity()
        return if (plan.id == 0L) {
            trainingPlanDao.upsert(entity)
        } else {
            trainingPlanDao.update(entity)
            plan.id
        }
    }

    override suspend fun deletePlan(plan: TrainingPlan) = trainingPlanDao.delete(plan.asEntity())

    override suspend fun duplicatePlan(planId: Long): Long = database.withTransaction {
        val original = trainingPlanDao.getById(planId) ?: return@withTransaction 0L
        val originalExercises = planExerciseDao.getForPlan(planId)
        val now = Instant.now()
        val newPlanId = trainingPlanDao.upsert(
            original.copy(
                id = 0,
                name = "${original.name} (Kopie)",
                erstelltAm = now,
                aktualisiertAm = now,
            ),
        )
        if (originalExercises.isNotEmpty()) {
            planExerciseDao.insertAll(
                originalExercises.map { it.copy(id = 0, planId = newPlanId) },
            )
        }
        newPlanId
    }

    override suspend fun savePlanExercises(planId: Long, exercises: List<PlanExercise>) = database.withTransaction {
        planExerciseDao.deleteAllForPlan(planId)
        if (exercises.isNotEmpty()) {
            val entities = exercises.mapIndexed { index, planExercise ->
                planExercise.asEntity().copy(id = 0, planId = planId, reihenfolge = index)
            }
            planExerciseDao.insertAll(entities)
        }
        Unit
    }

    override suspend fun speicherePlanKomplett(
        plan: TrainingPlan,
        exercises: List<PlanExercise>,
        altePlaeneArchivieren: Boolean,
    ): Long = database.withTransaction {
        val basis = plan.id.takeIf { it > 0 }?.let { getPlan(it) } ?: TrainingPlan(name = "")
        val savedPlanId = upsertPlan(
            basis.copy(
                id = plan.id,
                name = plan.name,
                beschreibung = plan.beschreibung,
                notizen = plan.notizen,
                wochentage = plan.wochentage,
                inRotation = plan.inRotation,
            ),
        )
        savePlanExercises(savedPlanId, exercises)
        if (altePlaeneArchivieren) {
            val aktive = observeActivePlans().first().map { it.id }
            archivieren(PlanArchiv.zuArchivieren(aktive, listOf(savedPlanId)))
        }
        savedPlanId
    }

    override suspend fun <T> inTransaktion(block: suspend () -> T): T = database.withTransaction { block() }

    override suspend fun aendereZielSaetze(planId: Long, exerciseId: Long, vorher: Int, nachher: Int): Int =
        planExerciseDao.aendereZielSaetze(planId, exerciseId, vorher, nachher)
}
