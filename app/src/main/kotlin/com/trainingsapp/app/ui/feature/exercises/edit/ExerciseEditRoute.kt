package com.trainingsapp.app.ui.feature.exercises.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ExerciseEditRoute(
    onNavigateBack: () -> Unit,
    viewModel: ExerciseEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    ExerciseEditScreen(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onMuscleGroupChange = viewModel::onMuscleGroupChange,
        onSubGroupChange = viewModel::onSubGroupChange,
        onCategoryChange = viewModel::onCategoryChange,
        onNotesChange = viewModel::onNotesChange,
        onZeitbasiertChange = viewModel::onZeitbasiertChange,
        onGeraetChange = viewModel::onGeraetChange,
        onSave = viewModel::save,
        onNavigateBack = onNavigateBack,
    )
}
