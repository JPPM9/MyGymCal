package com.trainingsapp.app.ui

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.core.notification.PausenAlarmPlaner
import com.trainingsapp.app.core.notification.SessionNotifier
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.local.entity.SetEntryEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.preferences.DataStoreTrainingPreferencesRepository
import com.trainingsapp.app.data.preferences.GespeichertePause
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.dataStore
import com.trainingsapp.app.data.repository.MotivationQuelle
import com.trainingsapp.app.data.repository.OfflineAchievementRepository
import com.trainingsapp.app.data.repository.OfflineActivityLogRepository
import com.trainingsapp.app.data.repository.OfflineExerciseRepository
import com.trainingsapp.app.data.repository.OfflineLocationRepository
import com.trainingsapp.app.data.repository.OfflineTrainingPlanRepository
import com.trainingsapp.app.data.repository.OfflineUserProfileRepository
import com.trainingsapp.app.data.repository.OfflineWorkoutSessionRepository
import com.trainingsapp.app.domain.achievements.AchievementSync
import com.trainingsapp.app.domain.progression.LeichteWoche
import com.trainingsapp.app.ui.feature.session.active.ActiveSessionUiState
import com.trainingsapp.app.ui.feature.session.active.ActiveSessionViewModel
import com.trainingsapp.app.domain.session.UebungsStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** Der Trainingsbildschirm mit echter Datenbank im Speicher: Sätze, Supersatz, „Rückgängig“ und Pause. */
@RunWith(AndroidJUnit4::class)
class ActiveSessionViewModelTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val speicher = ViewModelStore()
    private lateinit var db: AppDatabase
    private var sessionId = 0L
    private lateinit var vm: ActiveSessionViewModel

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        // Nur die Schlüssel des laufenden Trainings; die übrigen Einstellungen des Geräts bleiben.
        context.dataStore.edit {
            it.remove(SettingsKeys.SESSION_UEBUNGEN)
            it.remove(SettingsKeys.SESSION_PAUSE)
            it.remove(SettingsKeys.LEICHTE_WOCHE)
        }
        Unit
    }

    @After
    fun tearDown() {
        instrumentation.runOnMainSync { speicher.clear() }
        PausenAlarmPlaner(context).abbrechen()
        scope.cancel()
        db.close()
        // Die Einstellung liegt auf dem Gerät: keine leichtere Woche zurücklassen.
        runBlocking { context.dataStore.edit { it.remove(SettingsKeys.LEICHTE_WOCHE) } }
    }

    /** Plan mit „Bankdrücken“ und „Rudern“ (je 120 s Pause), auf Wunsch als Supersatz. */
    private fun starte(supersatz: Boolean = false) = runBlocking {
        val planId = db.trainingPlanDao().upsert(TrainingPlanEntity(name = "Testplan"))
        listOf("Bankdrücken", "Rudern").forEachIndexed { index, name ->
            val uebung = db.exerciseDao().upsert(ExerciseEntity(name = name, muskelgruppe = MuscleGroup.entries.first(), kategorie = ExerciseCategory.entries.first()))
            db.planExerciseDao().upsert(
                PlanExerciseEntity(planId = planId, exerciseId = uebung, reihenfolge = index, supersatzGruppe = if (supersatz) 1 else null, pausenSekunden = 120),
            )
        }
        sessionId = sessions().startSession(planId, "Testplan")
        oeffne()
    }

    private fun sessions() = OfflineWorkoutSessionRepository(db.workoutSessionDao(), db.setEntryDao(), scope)

    /** Wie beim Öffnen des Bildschirms: ein neues ViewModel für die Einheit; ein altes wird vorher verlassen. */
    private fun oeffne() {
        instrumentation.runOnMainSync {
            speicher.clear()
            val sessions = sessions()
            val plaene = OfflineTrainingPlanRepository(db, db.trainingPlanDao(), db.planExerciseDao(), db.exerciseDao())
            val profil = OfflineUserProfileRepository(db.userProfileDao(), db.activityEntryDao())
            val neu = ActiveSessionViewModel(
                sessions,
                plaene,
                AchievementSync(sessions, OfflineAchievementRepository(db.unlockedAchievementDao()), plaene, profil),
                DataStoreTrainingPreferencesRepository(context),
                SessionNotifier(context),
                PausenAlarmPlaner(context),
                OfflineExerciseRepository(db.exerciseDao()),
                MotivationQuelle(sessions, OfflineActivityLogRepository(db.activityLogDao()), profil, plaene, db.wochenregelDao()),
                OfflineLocationRepository(db.locationDao()),
                SavedStateHandle(mapOf("sessionId" to sessionId)),
            )
            val fabrik = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = neu as T
            }
            vm = ViewModelProvider(speicher, fabrik)[ActiveSessionViewModel::class.java]
        }
        warte { !it.isLoading && it.bloecke.size == 2 }
    }

    private fun warte(bedingung: (ActiveSessionUiState) -> Boolean): ActiveSessionUiState =
        runBlocking { withTimeout(10_000) { vm.uiState.first(bedingung) } }

    /** Der Test ist schneller als jeder Finger: erst weiter, wenn die Pause wirklich geschrieben ist. */
    private fun warteAufGespeichertePause() = runBlocking {
        val einstellungen = DataStoreTrainingPreferencesRepository(context)
        withTimeout(10_000) { while (einstellungen.pause(sessionId) == null) delay(50) }
    }

    private fun tu(aktion: ActiveSessionViewModel.() -> Unit) = instrumentation.runOnMainSync { vm.aktion() }

    private fun logge(uebung: Int) = tu { logSet(uiState.value.planExercises[uebung], 60.0, 8, null, null) }

    @Test
    fun einSatzWirdGespeichertUndStartetDiePlanPause() {
        starte()
        logge(0)
        val zustand = warte { it.loggedSets.size == 1 && it.restTimer != null }
        assertEquals(120, zustand.restTimer!!.gesamtSekunden)
        assertEquals(60.0, zustand.loggedSets.single().gewichtKg, 0.0)
    }

    @Test
    fun imSupersatzKommtDiePauseErstNachDerRunde() {
        starte(supersatz = true)
        val partner = vm.uiState.value.planExercises[1].exercise.id
        logge(0)
        warte { it.sprungZiel?.exerciseId == partner }
        assertNull(vm.uiState.value.restTimer)
        Thread.sleep(600) // Doppeltipp-Sperre
        logge(1)
        warte { it.restTimer != null }
    }

    @Test
    fun einGeloeschterSatzKommtMitRueckgaengigZurueck() {
        starte()
        logge(0)
        val satz = warte { it.loggedSets.size == 1 }.loggedSets.single()
        tu { deleteSet(satz) }
        warte { it.loggedSets.isEmpty() && it.satzAktion != null }
        tu { macheSatzAktionRueckgaengig() }
        assertEquals(satz.id, warte { it.loggedSets.size == 1 }.loggedSets.single().id)
    }

    @Test
    fun eineEntfernteUebungKommtMitRueckgaengigZurueck() {
        starte()
        val uebung = vm.uiState.value.planExercises[0].exercise
        tu { entferneUebung(uebung) }
        warte { it.bloecke.size == 1 }
        tu { macheUebungsAktionRueckgaengig() }
        warte { it.bloecke.size == 2 }
    }

    @Test
    fun diePauseLaesstSichVerlaengernUndUeberspringen() {
        starte()
        logge(0)
        warte { it.restTimer != null }
        tu { extendRestTimer(30) }
        assertEquals(150, warte { it.restTimer != null }.restTimer!!.gesamtSekunden)
        tu { skipRestTimer() }
        warte { it.restTimer == null }
    }

    @Test
    fun eineLaufendePauseUeberlebtDasVerlassen() {
        starte()
        logge(0)
        warte { it.restTimer != null }
        warteAufGespeichertePause()
        oeffne()
        val timer = warte { it.restTimer != null }.restTimer!!
        assertEquals(120, timer.gesamtSekunden)
        assertTrue(timer.verbleibendSekunden in 100..120)
    }

    @Test
    fun eineAbgelaufeneOderUebersprungenePauseKommtNichtZurueck() {
        starte()
        val einstellungen = DataStoreTrainingPreferencesRepository(context)
        runBlocking { einstellungen.speicherePause(sessionId, GespeichertePause(Instant.now().minusSeconds(1), 120, "Bankdrücken")) }
        oeffne()
        assertNull(vm.uiState.value.restTimer)
        logge(0)
        warte { it.restTimer != null }
        tu { skipRestTimer() }
        oeffne()
        assertNull(vm.uiState.value.restTimer)
    }

    /** Eine dritte Übung, die nicht im Plan steht. */
    private fun dips() = runBlocking {
        val id = db.exerciseDao().upsert(ExerciseEntity(name = "Dips", muskelgruppe = MuscleGroup.entries.first(), kategorie = ExerciseCategory.entries.first()))
        OfflineExerciseRepository(db.exerciseDao()).getById(id)!!
    }

    private fun ActiveSessionUiState.namen() = bloecke.map { it.planExercise.exercise.name }

    @Test
    fun eineGetauschteUebungStehtAnDerStelleDerAlten() {
        starte()
        val alt = vm.uiState.value.planExercises[0].exercise
        val neu = dips()
        tu { tauscheUebung(alt, neu) }
        warte { it.namen() == listOf("Dips", "Rudern") }
        tu { macheUebungsAktionRueckgaengig() }
        warte { it.namen() == listOf("Bankdrücken", "Rudern") }
    }

    @Test
    fun eineHinzugefuegteUebungStehtHinterDerGewaehlten() {
        starte()
        val nach = vm.uiState.value.planExercises[0].exercise.id
        val neu = dips()
        tu { fuegeUebungHinzu(neu, nach) }
        warte { it.namen() == listOf("Bankdrücken", "Dips", "Rudern") }
    }

    @Test
    fun einDuplizierterSatzVerschwindetMitRueckgaengig() {
        starte()
        logge(0)
        val satz = warte { it.loggedSets.size == 1 }.loggedSets.single()
        Thread.sleep(600) // Doppeltipp-Sperre
        tu { dupliziereSatz(satz) }
        warte { it.loggedSets.size == 2 && it.satzAktion != null }
        tu { macheSatzAktionRueckgaengig() }
        assertEquals(satz.id, warte { it.loggedSets.size == 1 }.loggedSets.single().id)
    }

    @Test
    fun eineAbgeschlosseneUebungLaesstSichWiederOeffnen() {
        starte()
        val uebung = vm.uiState.value.planExercises[0].exercise
        tu { schliesseUebungAb(uebung) }
        warte { it.bloecke.first().status == UebungsStatus.FERTIG }
        tu { macheUebungsAktionRueckgaengig() }
        warte { it.bloecke.first().status == UebungsStatus.AKTIV }
    }

    @Test
    fun inUndNachDerLeichterenWocheZaehltDasLetzteNormaleTraining() {
        starte()
        val uebung = vm.uiState.value.planExercises[0].exercise
        val jetzt = Instant.now()
        runBlocking {
            // Normal mit 80 kg vor zehn Tagen, leicht mit 70 kg vor drei Tagen.
            listOf(10L to 80.0, 3L to 70.0).forEach { (tage, kg) ->
                val start = jetzt.minusSeconds(tage * 86_400)
                val alt = db.workoutSessionDao().upsert(WorkoutSessionEntity(startZeit = start, istAbgeschlossen = true))
                db.setEntryDao().upsert(
                    SetEntryEntity(sessionId = alt, exerciseId = uebung.id, exerciseName = uebung.name, satzNummer = 1, gewichtKg = kg, wiederholungen = 8, timestamp = start),
                )
            }
            DataStoreTrainingPreferencesRepository(context).speichereLeichteWoche(LeichteWoche(jetzt.minusSeconds(4 * 86_400), jetzt.minusSeconds(86_400)))
        }
        oeffne()
        assertEquals(80.0, vm.uiState.value.previousSets[uebung.id]!!.single().gewichtKg, 0.0)
        runBlocking { DataStoreTrainingPreferencesRepository(context).speichereLeichteWoche(LeichteWoche(jetzt.minusSeconds(4 * 86_400), jetzt.plusSeconds(86_400))) }
        oeffne()
        val zustand = vm.uiState.value
        assertEquals(70.0, zustand.naechsterSchrittFor(zustand.planExercises[0])!!.gewichtKg, 0.0)
    }

    @Test
    fun einBeendetesTrainingBehaeltKeinePause() {
        starte()
        logge(0)
        warte { it.restTimer != null }
        tu { finishSession(null) }
        warte { it.isFinished }
        runBlocking { assertNull(DataStoreTrainingPreferencesRepository(context).pause(sessionId)) }
    }
}
