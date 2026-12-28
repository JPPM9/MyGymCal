package com.trainingsapp.app.di

import com.trainingsapp.app.data.local.dao.FoodEntryDao
import com.trainingsapp.app.data.local.dao.FoodItemDao
import com.trainingsapp.app.data.local.dao.LocationDao
import com.trainingsapp.app.data.local.dao.WaterDayDao
import com.trainingsapp.app.data.local.dao.WochenregelDao
import android.content.Context
import androidx.room.Room
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.MIGRATION_5_6
import com.trainingsapp.app.data.local.dao.ActivityEntryDao
import com.trainingsapp.app.data.local.dao.ActivityLogDao
import com.trainingsapp.app.data.local.dao.BodyMetricDao
import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.data.local.dao.GoalDao
import com.trainingsapp.app.data.local.dao.PlanExerciseDao
import com.trainingsapp.app.data.local.dao.SetEntryDao
import com.trainingsapp.app.data.local.dao.TrainingPlanDao
import com.trainingsapp.app.data.local.dao.UnlockedAchievementDao
import com.trainingsapp.app.data.local.dao.UserProfileDao
import com.trainingsapp.app.data.local.dao.WorkoutSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addMigrations(MIGRATION_5_6)
            .build()
    // Seed-Daten werden nicht hier, sondern über ExerciseSeeder.seedIfEmpty() beim
    // App-Start eingespielt — das greift auch für bereits existierende Datenbanken.

    @Provides
    fun provideExerciseDao(database: AppDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideTrainingPlanDao(database: AppDatabase): TrainingPlanDao = database.trainingPlanDao()

    @Provides
    fun providePlanExerciseDao(database: AppDatabase): PlanExerciseDao = database.planExerciseDao()

    @Provides
    fun provideWorkoutSessionDao(database: AppDatabase): WorkoutSessionDao = database.workoutSessionDao()

    @Provides
    fun provideSetEntryDao(database: AppDatabase): SetEntryDao = database.setEntryDao()

    @Provides
    fun provideUserProfileDao(database: AppDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    fun provideActivityEntryDao(database: AppDatabase): ActivityEntryDao = database.activityEntryDao()

    @Provides
    fun provideBodyMetricDao(database: AppDatabase): BodyMetricDao = database.bodyMetricDao()

    @Provides
    fun provideGoalDao(database: AppDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideUnlockedAchievementDao(database: AppDatabase): UnlockedAchievementDao = database.unlockedAchievementDao()

    @Provides
    fun provideWaterDayDao(database: AppDatabase): WaterDayDao = database.waterDayDao()

    @Provides
    fun provideFoodItemDao(database: AppDatabase): FoodItemDao = database.foodItemDao()

    @Provides
    fun provideFoodEntryDao(database: AppDatabase): FoodEntryDao = database.foodEntryDao()

    @Provides
    fun provideActivityLogDao(database: AppDatabase): ActivityLogDao = database.activityLogDao()

    @Provides
    fun provideLocationDao(database: AppDatabase): LocationDao = database.locationDao()

    @Provides
    fun provideWochenregelDao(database: AppDatabase): WochenregelDao = database.wochenregelDao()
}
