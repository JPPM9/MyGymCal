package com.trainingsapp.app.ui.feature.plans.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun PlanEditRoute(
    onNavigateBack: () -> Unit,
    viewModel: PlanEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val availableExercises by viewModel.availableExercises.collectAsState()
    val tempo by viewModel.tempo.collectAsState()
    val ort by viewModel.aktuellerOrt.collectAsState()

    PlanEditScreen(
        uiState = uiState,
        availableExercises = availableExercises,
        tempoFaktor = tempo.faktor,
        ort = ort,
        onNameChange = viewModel::onNameChange,
        onBeschreibungChange = viewModel::onBeschreibungChange,
        onNotizenChange = viewModel::onNotizenChange,
        onWeekdayToggle = viewModel::onWeekdayToggle,
        onRotationToggle = viewModel::onRotationToggle,
        onShowExercisePicker = viewModel::onShowExercisePicker,
        onAddExercise = viewModel::addExercise,
        onRemoveExercise = viewModel::removeExercise,
        onMoveExercise = viewModel::moveExercise,
        onZielSaetzeChange = viewModel::updateZielSaetze,
        onZielWiederholungenChange = viewModel::updateZielWiederholungen,
        onExerciseNotesChange = viewModel::updateExerciseNotes,
        onPausenSekundenChange = viewModel::updatePausenSekunden,
        onToggleSelectionMode = viewModel::toggleSelectionMode,
        onToggleSelectedForSuperset = viewModel::toggleSelectedForSuperset,
        onConfirmSupersetGrouping = viewModel::confirmSupersetGrouping,
        onRemoveFromSuperset = viewModel::removeFromSuperset,
        onSave = viewModel::save,
        onNavigateBack = onNavigateBack,
    )
}
