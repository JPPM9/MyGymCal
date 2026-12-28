package com.trainingsapp.app.ui.feature.plans.edit

import androidx.lifecycle.SavedStateHandle
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingPlanDetail
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.plans.TrainingsTempoQuelle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlanEditViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Doppeltippen auf Speichern speichert Plan nur genau einmal`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var speicherAufrufe = 0

        val planRepo = object : TrainingPlanRepository {
            override fun observeActivePlans(): Flow<List<TrainingPlan>> = flowOf(emptyList())
            override fun observeArchivedPlans(): Flow<List<TrainingPlan>> = flowOf(emptyList())
            override suspend fun archivieren(planIds: List<Long>) {}
            override suspend fun wiederherstellen(planId: Long) {}
            override suspend fun aendereZielSaetze(planId: Long, exerciseId: Long, vorher: Int, nachher: Int) = 0
            override fun observePlanExerciseSummaries(): Flow<Map<Long, List<PlanExerciseSummary>>> = flowOf(emptyMap())
            override fun observePlanDetail(planId: Long): Flow<TrainingPlanDetail?> = flowOf(null)
            override suspend fun getPlan(planId: Long): TrainingPlan? = null
            override suspend fun upsertPlan(plan: TrainingPlan): Long = 1L
            override suspend fun deletePlan(plan: TrainingPlan) {}
            override suspend fun duplicatePlan(planId: Long): Long = 1L
            override suspend fun savePlanExercises(planId: Long, exercises: List<PlanExercise>) {}
            override suspend fun speicherePlanKomplett(plan: TrainingPlan, exercises: List<PlanExercise>, altePlaeneArchivieren: Boolean): Long {
                speicherAufrufe++
                gate.await()
                return 1L
            }
            override suspend fun <T> inTransaktion(block: suspend () -> T): T = block()
        }
        val exerciseRepo = object : ExerciseRepository {
            override fun observeActive(): Flow<List<Exercise>> = flowOf(emptyList())
            override fun observeAll(): Flow<List<Exercise>> = flowOf(emptyList())
            override suspend fun getById(id: Long): Exercise? = null
            override suspend fun upsert(exercise: Exercise): Long = 1L
            override suspend fun delete(exercise: Exercise) {}
            override suspend fun archive(exerciseId: Long) {}
            override suspend fun canDelete(exerciseId: Long): Boolean = true
        }
        val sessionRepo = object : WorkoutSessionRepository {
            override fun observeCompletedSessions(): Flow<List<WorkoutSession>> = flowOf(emptyList())
            override fun observeMostRecentCompleted() = emptyFlow<WorkoutSession?>()
            override fun observeOpenSession() = emptyFlow<com.trainingsapp.app.data.model.OffeneSession?>()
            override fun observeSessionDetail(sessionId: Long) = emptyFlow<com.trainingsapp.app.data.model.WorkoutSessionDetail?>()
            override fun observeAllSetsForCompletedSessions() = flowOf(emptyList<com.trainingsapp.app.data.model.SetEntry>())
            override suspend fun getSession(sessionId: Long) = null
            override suspend fun getCompletedSessions() = emptyList<WorkoutSession>()
            override suspend fun getSetsForCompletedSessions() = emptyList<com.trainingsapp.app.data.model.SetEntry>()
            override suspend fun getSetsForExerciseIncluding(exerciseId: Long, currentSessionId: Long) = emptyList<com.trainingsapp.app.data.model.SetEntry>()
            override suspend fun getLastSetForExercise(exerciseId: Long) = null
            override suspend fun getBestWeight(exerciseId: Long, currentSessionId: Long) = null
            override suspend fun getPreviousSessionSets(exerciseId: Long, before: java.time.Instant, excludeSessionId: Long) = emptyList<com.trainingsapp.app.data.model.SetEntry>()
            override suspend fun startSession(planId: Long?, planName: String?) = 1L
            override suspend fun logSet(set: com.trainingsapp.app.data.model.SetEntry) = 1L
            override suspend fun updateSet(set: com.trainingsapp.app.data.model.SetEntry) {}
            override suspend fun deleteSet(set: com.trainingsapp.app.data.model.SetEntry) {}
            override suspend fun finishSession(sessionId: Long, notizen: String?, endZeit: java.time.Instant) {}
            override suspend fun deleteSessions(ids: List<Long>) {}
        }
        val locationRepo = object : LocationRepository {
            override fun observeAll(): Flow<List<Location>> = flowOf(emptyList())
            override suspend fun getById(id: Long): Location? = null
            override suspend fun save(ort: Location): Long = 1L
            override suspend fun delete(ort: Location) {}
        }
        val prefsRepo = object : TrainingPreferencesRepository {
            override val leichteWoche: Flow<com.trainingsapp.app.domain.progression.LeichteWoche?> = flowOf(null)
            override suspend fun speichereLeichteWoche(woche: com.trainingsapp.app.domain.progression.LeichteWoche?) {}
            override val standardPauseSekunden = flowOf(90)
            override suspend fun setStandardPauseSekunden(sekunden: Int) {}
            override val benachrichtigungGefragt = flowOf(false)
            override suspend fun markiereBenachrichtigungGefragt() {}
            override val stangenGewichtKg = flowOf(20.0)
            override val sessionBenachrichtigungAktiv = flowOf(true)
            override suspend fun setStangenGewichtKg(kg: Double) {}
            override suspend fun setSessionBenachrichtigungAktiv(aktiv: Boolean) {}
            override val profilHinweisAusgeblendet = flowOf(false)
            override suspend fun blendeProfilHinweisAus() {}
            override val aktuellerOrtId = flowOf<Long?>(null)
            override suspend fun setAktuellerOrt(id: Long?) {}
            override val bestaetigteArbeitssaetze = flowOf(emptySet<String>())
            override suspend fun bestaetigeArbeitssaetze(schluessel: Set<String>) {}
            override suspend fun uebungsListe(sessionId: Long): LongArray? = null
            override suspend fun pause(sessionId: Long): com.trainingsapp.app.data.preferences.GespeichertePause? = null
            override suspend fun speicherePause(sessionId: Long, pause: com.trainingsapp.app.data.preferences.GespeichertePause?) = Unit
            override suspend fun speichereUebungsListe(sessionId: Long, liste: LongArray) {}
        }

        val vm = PlanEditViewModel(
            trainingPlanRepository = planRepo,
            exerciseRepository = exerciseRepo,
            tempoQuelle = TrainingsTempoQuelle(sessionRepo, planRepo),
            locationRepository = locationRepo,
            trainingPreferencesRepository = prefsRepo,
            savedStateHandle = SavedStateHandle(),
        )
        vm.onNameChange("Push")
        vm.save()
        vm.save()
        advanceUntilIdle()
        assertEquals(1, speicherAufrufe)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isSaved)
    }
}
