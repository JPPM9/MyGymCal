package com.trainingsapp.app.data.backup

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.core.notification.SessionNotifier
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.ExerciseSeeder
import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatenLoescherTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var loescher: AppDatenLoescher

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val seeder = ExerciseSeeder(db.exerciseDao(), CoroutineScope(SupervisorJob() + Dispatchers.IO))
        val manager = BackupManager(
            db, db.exerciseDao(), db.trainingPlanDao(), db.planExerciseDao(), db.workoutSessionDao(), db.setEntryDao(),
            db.userProfileDao(), db.activityEntryDao(), db.bodyMetricDao(), db.goalDao(), db.unlockedAchievementDao(),
            db.waterDayDao(), db.locationDao(), db.foodItemDao(), db.foodEntryDao(), db.activityLogDao(), db.wochenregelDao(), context,
        )
        val autoSicherung = AutoSicherung(manager, CoroutineScope(SupervisorJob() + Dispatchers.IO), context)
        loescher = AppDatenLoescher(db, seeder, SessionNotifier(context), autoSicherung, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun alleLoeschenLeertDatenUndSpieltStandardUebungenWiederEin() = runBlocking {
        db.trainingPlanDao().upsert(TrainingPlanEntity(name = "Test-Plan"))
        context.dataStore.edit { it[SettingsKeys.BAR_WEIGHT] = 15.0 }

        loescher.alleLoeschen()

        assertTrue(db.trainingPlanDao().getAll().isEmpty())
        assertTrue(context.dataStore.data.first().asMap().isEmpty())
        assertEquals(SeedData.exercises.size, db.exerciseDao().getAll().size)
    }
}
