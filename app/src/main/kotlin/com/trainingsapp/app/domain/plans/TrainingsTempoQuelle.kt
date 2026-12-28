package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * Misst das eigene Trainingstempo an den abgeschlossenen Trainings: Jede Einheit wird mit den
 * tatsächlich geloggten Sätzen (inklusive Aufwärmsätzen, die kosten ja auch Zeit) und den
 * Pausen ihres Plans geschätzt und mit der gemessenen Dauer verglichen.
 */
class TrainingsTempoQuelle @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
) {

    fun observe(): Flow<Tempo> = combine(
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        trainingPlanRepository.observePlanExerciseSummaries(),
    ) { sessions, saetze, plaene ->
        val saetzeJeSession = saetze.groupBy { it.sessionId }
        val messungen = sessions.mapNotNull { session ->
            val dauer = session.dauerSekunden ?: return@mapNotNull null
            val pausen = session.planId?.let { plaene[it] }.orEmpty().associate { it.exerciseId to it.pausenSekunden }
            val uebungen = saetzeJeSession[session.id].orEmpty()
                .groupBy { it.exerciseId }
                .map { (exerciseId, saetzeDerUebung) -> UebungsUmfang(saetzeDerUebung.size, pausen[exerciseId]) }
            TrainingsMessung(dauer, uebungen)
        }
        TrainingsTempo.berechne(messungen)
    }.distinctUntilChanged()
}
