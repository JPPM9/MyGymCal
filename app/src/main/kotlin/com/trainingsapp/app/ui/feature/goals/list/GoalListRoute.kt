package com.trainingsapp.app.ui.feature.goals.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun GoalListRoute(
    onAddGoal: () -> Unit,
    onEditGoal: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: GoalListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    GoalListScreen(
        uiState = uiState,
        onAddGoal = onAddGoal,
        onEditGoal = onEditGoal,
        onArchiveGoal = viewModel::archiveGoal,
        onDeleteGoal = viewModel::deleteGoal,
        onNavigateBack = onNavigateBack,
    )
}
