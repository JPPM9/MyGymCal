package com.trainingsapp.app.ui.feature.goals.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.GoalRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.goals.GoalProgressCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GoalListViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
) : ViewModel() {

    val uiState: StateFlow<GoalListUiState> = combine(
        goalRepository.observeActive(),
        bodyMetricRepository.observeAll(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
    ) { goals, bodyMetrics, setEntries ->
        val withProgress = goals.map { goal ->
            GoalWithProgress(goal, GoalProgressCalculator.calculate(goal, bodyMetrics, setEntries))
        }
        GoalListUiState.Success(withProgress)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalListUiState.Loading,
    )

    fun archiveGoal(goalId: Long) {
        viewModelScope.launch { goalRepository.archive(goalId) }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch { goalRepository.delete(goal) }
    }
}
