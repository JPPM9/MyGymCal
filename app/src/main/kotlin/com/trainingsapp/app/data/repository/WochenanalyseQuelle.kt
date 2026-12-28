package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.domain.insights.Wochenanalyse
import com.trainingsapp.app.domain.insights.WochenanalyseRechner
import com.trainingsapp.app.domain.insights.Wochenziel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import javax.inject.Inject

/** Führt Trainings, Aktivitäten, Profil und Pläne für die Wochenanalyse zusammen (Startseite und Statistik). */
class WochenanalyseQuelle @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val exerciseRepository: ExerciseRepository,
    private val activityLogRepository: ActivityLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
) {
    private class Umfeld(
        val aktivitaeten: List<Aktivitaet>,
        val profil: UserProfile?,
        val plaene: List<TrainingPlan>,
        val planUebungen: Map<Long, List<PlanExerciseSummary>>,
    )

    fun analyse(heute: Flow<LocalDate>): Flow<Wochenanalyse?> = combine(
        heute,
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        exerciseRepository.observeAll(),
        combine(
            activityLogRepository.observeAll(),
            userProfileRepository.observeProfile(),
            trainingPlanRepository.observeActivePlans(),
            trainingPlanRepository.observePlanExerciseSummaries(),
            ::Umfeld,
        ),
    ) { tag, sessions, sets, uebungen, umfeld ->
        val nachId = uebungen.associateBy { it.id }
        val aktiv = umfeld.plaene.map { it.id }.toSet()
        val planGruppen = umfeld.planUebungen.filterKeys { it in aktiv }.values.flatten()
            .mapNotNull { nachId[it.exerciseId]?.muskelgruppe }.toSet()
        WochenanalyseRechner.berechne(
            sessions, sets, nachId, umfeld.aktivitaeten,
            Wochenziel.aus(umfeld.profil?.training, umfeld.plaene), planGruppen, umfeld.profil?.training?.ziel, tag,
            imDefizit = umfeld.profil?.aktivesZiel in setOf(Ernaehrungsziel.CUT, Ernaehrungsziel.MINI_CUT),
        )
    }.flowOn(Dispatchers.Default)
}
