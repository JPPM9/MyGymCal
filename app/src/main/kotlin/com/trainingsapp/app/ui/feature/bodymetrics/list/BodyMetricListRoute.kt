package com.trainingsapp.app.ui.feature.bodymetrics.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun BodyMetricListRoute(
    onAddEntry: () -> Unit,
    onEditEntry: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: BodyMetricListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    BodyMetricListScreen(
        uiState = uiState,
        onMetricSelected = viewModel::onMetricSelected,
        onAddEntry = onAddEntry,
        onEditEntry = onEditEntry,
        onDeleteEntry = viewModel::deleteEntry,
        onNavigateBack = onNavigateBack,
        onRenphoFileSelected = viewModel::onRenphoFileSelected,
        onConfirmRenphoImport = viewModel::confirmRenphoImport,
        onDismissRenphoImport = viewModel::dismissRenphoImport,
        onDismissRenphoError = viewModel::dismissRenphoError,
    )
}
