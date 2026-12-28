package com.trainingsapp.app.ui.feature.plans.list

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.domain.plans.FussballPlan
import com.trainingsapp.app.domain.plans.TrainingsTempoQuelle
import com.trainingsapp.app.domain.plans.DauerSchaetzer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.ui.feature.session.common.SessionStartHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlanListViewModel @Inject constructor(
    private val trainingPlanRepository: TrainingPlanRepository,
    private val sessionStartHandler: SessionStartHandler,
    exerciseRepository: ExerciseRepository,
    tempoQuelle: TrainingsTempoQuelle,
) : ViewModel() {

    val uiState: StateFlow<PlanListUiState> = combine(
        trainingPlanRepository.observeActivePlans(),
        // Zählung direkt aus den Übungsvorgaben ableiten — eine gemeinsame Abfrage statt N Einzelabfragen.
        combine(trainingPlanRepository.observePlanExerciseSummaries(), exerciseRepository.observeAll()) { umfaenge, uebungen ->
            val namen = uebungen.associate { it.id to standardText(it.name) }
            val counts = umfaenge.mapValues { it.value.size }
            val dauer = umfaenge.mapValues { (_, liste) ->
                liste.map { FussballPlan.umfang(namen[it.exerciseId].orEmpty(), it.zielSaetze ?: DauerSchaetzer.STANDARD_SAETZE, it.pausenSekunden) }
            }
            counts to dauer
        },
        tempoQuelle.observe(),
        trainingPlanRepository.observeArchivedPlans(),
    ) { plans, (counts, umfaenge), tempo, archiviert ->
        val dauer = umfaenge.mapValues { (_, uebungen) -> DauerSchaetzer.minuten(uebungen, tempo.faktor) }
        PlanListUiState.Success(plans, counts, dauer, archiviert)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlanListUiState.Loading,
        )

    fun duplicate(planId: Long) {
        viewModelScope.launch { trainingPlanRepository.duplicatePlan(planId) }
    }

    fun wiederherstellen(plan: TrainingPlan) {
        viewModelScope.launch { trainingPlanRepository.wiederherstellen(plan.id) }
    }

    fun delete(plan: TrainingPlan) {
        viewModelScope.launch { trainingPlanRepository.deletePlan(plan) }
    }

    // Trainingsstart mit Rückfrage bei offener Session (siehe SessionStartHandler).
    val startKonflikt = sessionStartHandler.konflikt

    fun startSession(plan: TrainingPlan, onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.starte(viewModelScope, plan, onSessionCreated)

    fun continueOpenSession(onSessionCreated: (Long) -> Unit) = sessionStartHandler.fortsetzen(onSessionCreated)

    fun saveOpenSessionAndStart(onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.speichernUndNeuStarten(viewModelScope, onSessionCreated)

    fun discardOpenSessionAndStart(onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.verwerfenUndNeuStarten(viewModelScope, onSessionCreated)

    fun cancelStart() = sessionStartHandler.abbrechen()
}
