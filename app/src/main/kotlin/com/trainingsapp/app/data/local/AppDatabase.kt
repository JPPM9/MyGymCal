package com.trainingsapp.app.data.local

import com.trainingsapp.app.data.local.dao.FoodEntryDao
import com.trainingsapp.app.data.local.dao.FoodItemDao
import com.trainingsapp.app.data.local.entity.FoodEntryEntity
import com.trainingsapp.app.data.local.entity.FoodItemEntity
import com.trainingsapp.app.data.local.entity.LocationEntity
import com.trainingsapp.app.data.local.dao.LocationDao
import com.trainingsapp.app.data.local.entity.WaterDayEntity
import com.trainingsapp.app.data.local.dao.WochenregelDao
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import com.trainingsapp.app.data.local.dao.WaterDayDao
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.trainingsapp.app.data.local.dao.ActivityEntryDao
import com.trainingsapp.app.data.local.dao.BodyMetricDao
import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.data.local.dao.GoalDao
import com.trainingsapp.app.data.local.dao.PlanExerciseDao
import com.trainingsapp.app.data.local.dao.SetEntryDao
import com.trainingsapp.app.data.local.dao.TrainingPlanDao
import com.trainingsapp.app.data.local.dao.UnlockedAchievementDao
import com.trainingsapp.app.data.local.dao.UserProfileDao
import com.trainingsapp.app.data.local.dao.WorkoutSessionDao
import com.trainingsapp.app.data.local.entity.ActivityEntryEntity
import com.trainingsapp.app.data.local.entity.ActivityLogEntity
import com.trainingsapp.app.data.local.dao.ActivityLogDao
import com.trainingsapp.app.data.local.entity.BodyMetricEntryEntity
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.local.entity.GoalEntity
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.local.entity.SetEntryEntity
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.local.entity.UserProfileEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity

@Database(
    entities = [
        ExerciseEntity::class,
        TrainingPlanEntity::class,
        PlanExerciseEntity::class,
        WorkoutSessionEntity::class,
        SetEntryEntity::class,
        UserProfileEntity::class,
        ActivityEntryEntity::class,
        BodyMetricEntryEntity::class,
        GoalEntity::class,
        UnlockedAchievementEntity::class,
        WaterDayEntity::class,
        LocationEntity::class,
        FoodItemEntity::class,
        FoodEntryEntity::class,
        ActivityLogEntity::class,
        WochenregelEntity::class,
    ],
    version = 17,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8, spec = Migration7To8::class),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10, spec = Migration9To10::class),
        AutoMigration(from = 10, to = 11),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 12, to = 13, spec = Migration12To13::class),
        AutoMigration(from = 13, to = 14),
        AutoMigration(from = 14, to = 15),
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 16, to = 17),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun trainingPlanDao(): TrainingPlanDao
    abstract fun planExerciseDao(): PlanExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun setEntryDao(): SetEntryDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun activityEntryDao(): ActivityEntryDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun goalDao(): GoalDao
    abstract fun unlockedAchievementDao(): UnlockedAchievementDao
    abstract fun waterDayDao(): WaterDayDao
    abstract fun locationDao(): LocationDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun foodEntryDao(): FoodEntryDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun wochenregelDao(): WochenregelDao

    companion object {
        const val DATABASE_NAME = "trainingsapp.db"
    }
}
