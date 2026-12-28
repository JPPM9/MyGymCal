package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.WochenregelDao
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.domain.motivation.AbschlussStand
import com.trainingsapp.app.domain.motivation.Motivation
import com.trainingsapp.app.domain.motivation.MotivationRechner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/** Führt Trainings, Sätze, Aktivitäten, Pläne und Profil für XP, Level, Herausforderungen, Liga und Duell zusammen. */
class MotivationQuelle @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val activityLogRepository: ActivityLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    private val wochenregelDao: WochenregelDao,
) {
    private class Umfeld(val plaene: List<TrainingPlan>, val training: TrainingProfile?, val regeln: List<WochenregelEntity>)

    private fun List<WochenregelEntity>.jeWoche() = associate { it.wochenStart to it.asModel() }

    fun motivation(heute: Flow<LocalDate>): Flow<Motivation> = combine(
        heute,
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        activityLogRepository.observeAll(),
        combine(
            trainingPlanRepository.observeActivePlans(),
            userProfileRepository.observeProfile(),
            wochenregelDao.observeAll(),
        ) { plaene, profil, regeln -> Umfeld(plaene, profil?.training, regeln) },
    ) { tag, sessions, sets, aktivitaeten, umfeld ->
        MotivationRechner.berechne(sessions, sets, aktivitaeten, umfeld.plaene, umfeld.training, tag, umfeld.regeln.jeWoche())
    }.flowOn(Dispatchers.Default)

    suspend fun abschluss(
        aktuelleSession: WorkoutSession,
        aktuelleSets: List<SetEntry>,
        heute: LocalDate = LocalDate.now(),
    ): AbschlussStand = withContext(Dispatchers.Default) {
        MotivationRechner.abschluss(
            abgeschlosseneSessions = workoutSessionRepository.getCompletedSessions(),
            abgeschlosseneSets = workoutSessionRepository.getSetsForCompletedSessions(),
            aktuelleSession = aktuelleSession,
            aktuelleSets = aktuelleSets,
            aktivitaeten = activityLogRepository.observeAll().first(),
            plaene = trainingPlanRepository.observeActivePlans().first(),
            profil = userProfileRepository.observeProfile().first()?.training,
            heute = heute,
            wochenregeln = wochenregelDao.getAll().jeWoche(),
        )
    }
}
