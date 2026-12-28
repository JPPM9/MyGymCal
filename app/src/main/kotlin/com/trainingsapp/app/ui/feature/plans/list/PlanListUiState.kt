package com.trainingsapp.app.ui.feature.plans.list

import com.trainingsapp.app.data.model.TrainingPlan

sealed interface PlanListUiState {
    data object Loading : PlanListUiState
    data class Success(
        val plans: List<TrainingPlan>,
        val exerciseCounts: Map<Long, Int> = emptyMap(),
        /** Geschätzte Dauer je Plan in Minuten (im eigenen Tempo, sobald bekannt). */
        val dauerMinuten: Map<Long, Int> = emptyMap(),
        val archiviert: List<TrainingPlan> = emptyList(),
    ) : PlanListUiState
}
