package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.model.mapper.withTraining
import com.trainingsapp.app.data.model.mapper.trainingProfile
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.local.dao.ActivityEntryDao
import com.trainingsapp.app.data.local.dao.UserProfileDao
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

interface UserProfileRepository {
    fun observeProfile(): Flow<UserProfile?>
    fun observeActivities(): Flow<List<ActivityEntry>>
    /** Speichert die Kalorien-/Körperdaten; Trainingsprofil und Kalorien-Anpassung bleiben dabei unverändert. */
    suspend fun saveProfile(profile: UserProfile)

    /** Speichert nur das Trainingsprofil; Kalorien-/Körperdaten bleiben unverändert. */
    suspend fun saveTrainingProfile(training: TrainingProfile)

    /** Speichert nur die übernommene Kalorien-Korrektur; ohne gespeichertes Profil passiert nichts. */
    suspend fun saveKalorienAnpassung(kcal: Int?, seit: LocalDate?, basis: Int? = null)
    suspend fun upsertActivity(entry: ActivityEntry)
    suspend fun deleteActivity(entry: ActivityEntry)
}

class OfflineUserProfileRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val activityEntryDao: ActivityEntryDao,
) : UserProfileRepository {

    override fun observeProfile(): Flow<UserProfile?> =
        userProfileDao.observeProfile().map { it?.asExternalModel() }

    override fun observeActivities(): Flow<List<ActivityEntry>> =
        activityEntryDao.observeAll().map { entities -> entities.map { it.asExternalModel() } }

    override suspend fun saveProfile(profile: UserProfile) {
        userProfileDao.aendere { alt ->
            profile.copy(
                aktualisiertAm = Instant.now(), kcalAnpassung = alt?.kcalAnpassung,
                kcalAnpassungSeit = alt?.kcalAnpassungSeit, kcalAnpassungBasis = alt?.kcalAnpassungBasis,
            ).asEntity().withTraining(alt?.trainingProfile() ?: TrainingProfile())
        }
    }

    override suspend fun saveTrainingProfile(training: TrainingProfile) {
        userProfileDao.aendere { (it ?: UserProfile().asEntity()).withTraining(training).copy(aktualisiertAm = Instant.now()) }
    }

    override suspend fun saveKalorienAnpassung(kcal: Int?, seit: LocalDate?, basis: Int?) {
        userProfileDao.aendere { it?.copy(kcalAnpassung = kcal, kcalAnpassungSeit = seit, kcalAnpassungBasis = basis, aktualisiertAm = Instant.now()) }
    }

    override suspend fun upsertActivity(entry: ActivityEntry) {
        activityEntryDao.upsert(entry.asEntity())
    }

    override suspend fun deleteActivity(entry: ActivityEntry) = activityEntryDao.delete(entry.asEntity())
}
