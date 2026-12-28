package com.trainingsapp.app.ui.feature.goals.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun GoalEditRoute(
    onNavigateBack: () -> Unit,
    viewModel: GoalEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val availableExercises by viewModel.availableExercises.collectAsState()

    GoalEditScreen(
        uiState = uiState,
        availableExercises = availableExercises,
        onTitelChange = viewModel::onTitelChange,
        onTypChange = viewModel::onTypChange,
        onZielwertChange = viewModel::onZielwertChange,
        onEinheitChange = viewModel::onEinheitChange,
        onExerciseChange = viewModel::onExerciseChange,
        onRichtungChange = viewModel::onRichtungChange,
        onAktuellerWertManuellChange = viewModel::onAktuellerWertManuellChange,
        onZieldatumChange = viewModel::onZieldatumChange,
        onNotizenChange = viewModel::onNotizenChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onNavigateBack = onNavigateBack,
    )
}
