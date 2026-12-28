package com.trainingsapp.app.ui.feature.history.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetEditor
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetNullbarSaver

@Composable
fun HistoryListRoute(
    onOpenSession: (Long) -> Unit,
    onStartTraining: () -> Unit,
    umschalter: @Composable () -> Unit = {},
    viewModel: HistoryListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    var aktivitaet by rememberSaveable(stateSaver = AktivitaetNullbarSaver) { mutableStateOf(null) }
    HistoryListScreen(
        uiState = uiState,
        onZeitraumChange = viewModel::onZeitraumChange,
        onExerciseFilterChange = viewModel::onExerciseFilterChange,
        onSucheChange = viewModel::onSucheChange,
        onResetFilter = viewModel::resetFilter,
        onOpenSession = onOpenSession,
        onStartTraining = onStartTraining,
        onToggleSelection = viewModel::toggleSelection,
        onClearSelection = viewModel::clearSelection,
        onDeleteSelected = viewModel::deleteSelected,
        onOpenAktivitaet = { aktivitaet = it },
        umschalter = umschalter,
    )
    aktivitaet?.let { AktivitaetEditor(it, onFertig = { aktivitaet = null }) }
}
