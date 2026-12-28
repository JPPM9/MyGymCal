package com.trainingsapp.app.domain.achievements

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.repository.OfflineAchievementRepository
import com.trainingsapp.app.data.repository.OfflineTrainingPlanRepository
import com.trainingsapp.app.data.repository.OfflineUserProfileRepository
import com.trainingsapp.app.data.repository.OfflineWorkoutSessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class AchievementSyncTest {

    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java,
    ).build()
    private val scope = CoroutineScope(Dispatchers.Default)

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun sync(sessions: OfflineWorkoutSessionRepository) = AchievementSync(
        sessions,
        OfflineAchievementRepository(db.unlockedAchievementDao()),
        OfflineTrainingPlanRepository(db, db.trainingPlanDao(), db.planExerciseDao(), db.exerciseDao()),
        OfflineUserProfileRepository(db.userProfileDao(), db.activityEntryDao()),
    )

    /** Erreichte Serien aus der früheren Tagesserie bleiben, bis es gar kein Training mehr gibt. */
    @Test
    fun serienErfolgBleibtSolangeEsTrainingsGibt() = runBlocking {
        val sessions = OfflineWorkoutSessionRepository(db.workoutSessionDao(), db.setEntryDao(), scope)
        val id = db.workoutSessionDao().upsert(
            WorkoutSessionEntity(planId = null, planName = "Push", startZeit = Instant.ofEpochMilli(1_700_000_000_000), istAbgeschlossen = true),
        )
        db.unlockedAchievementDao().insertAll(listOf(UnlockedAchievementEntity("serie_7", Instant.ofEpochMilli(1_700_000_050_000))))

        sync(sessions).entferneNichtMehrErfuellte()
        assertEquals(listOf("serie_7"), db.unlockedAchievementDao().getAll().map { it.achievementId })

        sessions.deleteSessions(listOf(id))
        sync(sessions).entferneNichtMehrErfuellte()
        assertEquals(emptyList<String>(), db.unlockedAchievementDao().getAll().map { it.achievementId })
    }

    /** Wie beim Import: erst wurde die leere Liste angezeigt, dann kommen Trainings und Erfolge in die DB. */
    @Test
    fun abgleichNutztDenAktuellenStandUndKeinenZwischenspeicher() = runBlocking {
        val sessions = OfflineWorkoutSessionRepository(db.workoutSessionDao(), db.setEntryDao(), scope)
        val sync = sync(sessions)
        sessions.observeCompletedSessions().first()
        sessions.observeAllSetsForCompletedSessions().first()
        delay(5_500) // länger als WhileSubscribed(5_000): der Zwischenspeicher wird nicht mehr aktualisiert

        db.workoutSessionDao().upsert(
            WorkoutSessionEntity(planId = null, planName = "Push", startZeit = Instant.ofEpochMilli(1_700_000_000_000), istAbgeschlossen = true),
        )
        val damals = Instant.ofEpochMilli(1_700_000_050_000)
        db.unlockedAchievementDao().insertAll(
            listOf(UnlockedAchievementEntity("erstes_training", damals), UnlockedAchievementEntity("aus_alten_daten", damals)),
        )

        sync.gleicheAb()

        // Gültige Erfolge behalten ihr Datum, fremde verschwinden.
        assertEquals(
            listOf(UnlockedAchievementEntity("erstes_training", damals)),
            db.unlockedAchievementDao().getAll(),
        )
    }
}
