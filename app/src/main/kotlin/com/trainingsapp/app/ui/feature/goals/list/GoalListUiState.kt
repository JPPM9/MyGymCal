package com.trainingsapp.app.ui.feature.goals.list

import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.domain.goals.GoalProgress

data class GoalWithProgress(val goal: Goal, val progress: GoalProgress)

sealed interface GoalListUiState {
    data object Loading : GoalListUiState
    data class Success(val goals: List<GoalWithProgress>) : GoalListUiState
}
