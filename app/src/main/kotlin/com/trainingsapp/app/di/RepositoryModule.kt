package com.trainingsapp.app.di

import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.data.repository.OfflineTagebuchRepository
import com.trainingsapp.app.data.health.HealthConnectQuelle
import com.trainingsapp.app.data.health.GesundheitsQuelle
import com.trainingsapp.app.data.repository.OfflineLocationRepository
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.data.repository.WaterRepository
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.OfflineActivityLogRepository
import com.trainingsapp.app.data.repository.OfflineWaterRepository
import com.trainingsapp.app.data.preferences.DataStoreTrainingPreferencesRepository
import com.trainingsapp.app.data.preferences.DataStoreThemePreferencesRepository
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.preferences.ThemePreferencesRepository
import com.trainingsapp.app.data.repository.AchievementRepository
import com.trainingsapp.app.data.repository.OfflineAchievementRepository
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.OfflineExerciseRepository
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.GoalRepository
import com.trainingsapp.app.data.repository.OfflineBodyMetricRepository
import com.trainingsapp.app.data.repository.OfflineGoalRepository
import com.trainingsapp.app.data.repository.OfflineTrainingPlanRepository
import com.trainingsapp.app.data.repository.OfflineUserProfileRepository
import com.trainingsapp.app.data.repository.OfflineWorkoutSessionRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTagebuchRepository(impl: OfflineTagebuchRepository): TagebuchRepository

    @Binds
    abstract fun bindGesundheitsQuelle(impl: HealthConnectQuelle): GesundheitsQuelle

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: OfflineExerciseRepository): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindTrainingPlanRepository(impl: OfflineTrainingPlanRepository): TrainingPlanRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutSessionRepository(impl: OfflineWorkoutSessionRepository): WorkoutSessionRepository

    @Binds
    @Singleton
    abstract fun bindThemePreferencesRepository(impl: DataStoreThemePreferencesRepository): ThemePreferencesRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(impl: OfflineUserProfileRepository): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindBodyMetricRepository(impl: OfflineBodyMetricRepository): BodyMetricRepository

    @Binds
    @Singleton
    abstract fun bindActivityLogRepository(impl: OfflineActivityLogRepository): ActivityLogRepository

    @Binds
    @Singleton
    abstract fun bindWaterRepository(impl: OfflineWaterRepository): WaterRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: OfflineLocationRepository): LocationRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(impl: OfflineGoalRepository): GoalRepository

    @Binds
    @Singleton
    abstract fun bindAchievementRepository(impl: OfflineAchievementRepository): AchievementRepository

    @Binds
    @Singleton
    abstract fun bindTrainingPreferencesRepository(
        impl: DataStoreTrainingPreferencesRepository,
    ): TrainingPreferencesRepository
}
