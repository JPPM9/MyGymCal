package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingPlanDetail
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanUebernahmeTest {

    private class FakeExerciseRepo : ExerciseRepository {
        val liste = MutableStateFlow<List<Exercise>>(emptyList())
        private var nextId = 1L

        override fun observeActive(): Flow<List<Exercise>> = liste.map { it.filterNot(Exercise::istArchiviert) }
        override fun observeAll(): Flow<List<Exercise>> = liste
        override suspend fun getById(id: Long): Exercise? = liste.value.firstOrNull { it.id == id }
        override suspend fun upsert(exercise: Exercise): Long {
            val id = if (exercise.id == 0L) nextId++ else exercise.id
            val gespeichert = exercise.copy(id = id)
            liste.value = liste.value.filterNot { it.id == id } + gespeichert
            return id
        }
        override suspend fun delete(exercise: Exercise) { liste.value = liste.value.filterNot { it.id == exercise.id } }
        override suspend fun archive(exerciseId: Long) {}
        override suspend fun canDelete(exerciseId: Long): Boolean = true
    }

    private class FakePlanRepo : TrainingPlanRepository {
        val plaene = MutableStateFlow<List<TrainingPlan>>(emptyList())
        val planUebungen = MutableStateFlow<Map<Long, List<PlanExercise>>>(emptyMap())
        private var nextId = 1L

        override fun observeActivePlans(): Flow<List<TrainingPlan>> = plaene.map { it.filterNot(TrainingPlan::istArchiviert) }
        override fun observeArchivedPlans(): Flow<List<TrainingPlan>> = plaene.map { it.filter(TrainingPlan::istArchiviert) }
        override suspend fun archivieren(planIds: List<Long>) {
            plaene.value = plaene.value.map { if (it.id in planIds) it.copy(istArchiviert = true) else it }
        }
        override suspend fun wiederherstellen(planId: Long) {}
        override suspend fun aendereZielSaetze(planId: Long, exerciseId: Long, vorher: Int, nachher: Int) = 0
        override fun observePlanExerciseSummaries(): Flow<Map<Long, List<PlanExerciseSummary>>> =
            planUebungen.map { m -> m.mapValues { (_, list) -> list.map { PlanExerciseSummary(it.exercise.id, it.zielSaetze, it.pausenSekunden) } } }
        override fun observePlanDetail(planId: Long): Flow<TrainingPlanDetail?> =
            plaene.map { list -> list.firstOrNull { it.id == planId }?.let { TrainingPlanDetail(it, planUebungen.value[planId].orEmpty()) } }
        override suspend fun getPlan(planId: Long): TrainingPlan? = plaene.value.firstOrNull { it.id == planId }
        override suspend fun upsertPlan(plan: TrainingPlan): Long {
            val id = if (plan.id == 0L) nextId++ else plan.id
            val gespeichert = plan.copy(id = id)
            plaene.value = plaene.value.filterNot { it.id == id } + gespeichert
            return id
        }
        override suspend fun deletePlan(plan: TrainingPlan) {}
        override suspend fun duplicatePlan(planId: Long): Long = 0L
        override suspend fun savePlanExercises(planId: Long, exercises: List<PlanExercise>) {
            planUebungen.value = planUebungen.value + (planId to exercises)
        }
        override suspend fun speicherePlanKomplett(plan: TrainingPlan, exercises: List<PlanExercise>, altePlaeneArchivieren: Boolean): Long = 0L
        override suspend fun <T> inTransaktion(block: suspend () -> T): T {
            val altPlaene = plaene.value
            val altUebungen = planUebungen.value
            return try {
                block()
            } catch (e: Throwable) {
                plaene.value = altPlaene
                planUebungen.value = altUebungen
                throw e
            }
        }
    }

    private fun vorschlag(uebungsName: String) = PlanVorschlag(
        vorlage = PlanVorlage("gk", "Ganzkörper", emptyList()),
        empfohlen = true,
        begruendung = "",
        hinweise = emptyList(),
        tage = listOf(
            VorschlagTag(
                name = "Ganzkörper A",
                wochentage = listOf(Weekday.MONTAG, Weekday.DONNERSTAG),
                uebungen = listOf(VorschlagUebung(uebungsName, UebungsRolle.HORIZONTAL_DRUECKEN, 3, "8–10", 90)),
                geschaetzteMinuten = 45,
            ),
        ),
    )

    @Test
    fun `uebernimmt Katalog-Uebung und archiviert alte Plaene atomar`() = runTest {
        val exerciseRepo = FakeExerciseRepo()
        val planRepo = FakePlanRepo()
        val altPlanId = planRepo.upsertPlan(TrainingPlan(name = "Alter Plan"))
        val sut = PlanUebernahme(exerciseRepo, planRepo)

        val neueIds = sut.uebernehmen(vorschlag("Bankdrücken (Langhantel)"), ersetzen = false, altePlaeneArchivieren = true)

        assertEquals(1, neueIds.size)
        assertTrue(planRepo.getPlan(altPlanId)!!.istArchiviert)
        assertEquals("Bankdrücken (Langhantel)", exerciseRepo.liste.value.single().name)
        assertEquals(1, planRepo.planUebungen.value[neueIds.single()]!!.size)
    }

    @Test
    fun `fehlende Katalog-Uebung laesst keinen halben Plan zurueck`() = runTest {
        val exerciseRepo = FakeExerciseRepo()
        val planRepo = FakePlanRepo()
        val sut = PlanUebernahme(exerciseRepo, planRepo)

        val fehler = runCatching {
            sut.uebernehmen(vorschlag("Unbekannte Fantasie-Uebung"))
        }.exceptionOrNull()

        assertTrue(fehler != null)
        assertTrue(planRepo.plaene.value.isEmpty())
        assertTrue(planRepo.planUebungen.value.isEmpty())
    }

    @Test
    fun `ersetzen aktualisiert bestehenden gleichnamigen Plan unter gleicher ID`() = runTest {
        val exerciseRepo = FakeExerciseRepo()
        exerciseRepo.upsert(Exercise(name = "Bankdrücken (Langhantel)", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL))
        val planRepo = FakePlanRepo()
        val bestehendId = planRepo.upsertPlan(TrainingPlan(name = "Ganzkörper A", wochentage = setOf(Weekday.DIENSTAG)))
        val sut = PlanUebernahme(exerciseRepo, planRepo)

        val ids = sut.uebernehmen(vorschlag("Bankdrücken (Langhantel)"), ersetzen = true)

        assertEquals(listOf(bestehendId), ids)
        assertEquals(setOf(Weekday.MONTAG, Weekday.DONNERSTAG), planRepo.getPlan(bestehendId)!!.wochentage)
    }
}
