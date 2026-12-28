package com.trainingsapp.app.ui.feature.history.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SessionDetailRoute(
    onNavigateBack: () -> Unit,
    viewModel: SessionDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val satzAktion by viewModel.satzAktion.collectAsState()
    SessionDetailScreen(
        uiState = uiState,
        satzAktion = satzAktion,
        onLoescheSatz = viewModel::loescheSatz,
        onDupliziereSatz = viewModel::dupliziereSatz,
        onSatzAktionRueckgaengig = viewModel::macheSatzAktionRueckgaengig,
        onClearSatzAktion = viewModel::clearSatzAktion,
        onNavigateBack = onNavigateBack,
        onEditSet = viewModel::updateSet,
        onAlsAufwaermsaetze = viewModel::markiereAlsAufwaermsaetze,
        onKeineAufwaermsaetze = viewModel::bestaetigeArbeitssaetze,
        onDeleteSession = { viewModel.deleteSession(onDeleted = onNavigateBack) },
    )
}
