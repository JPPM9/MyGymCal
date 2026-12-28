package com.trainingsapp.app.ui.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    onOpenProfil: () -> Unit,
    onOpenOrte: () -> Unit,
    onOpenQuellen: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val autoStand by viewModel.autoStand.collectAsState()
    SettingsScreen(
        uiState = uiState,
        autoStand = autoStand,
        onSicherungsOrdner = viewModel::onSicherungsOrdner,
        onAutoSicherungAus = viewModel::onAutoSicherungAus,
        onThemePreferenceChange = viewModel::onThemePreferenceChange,
        onDesignChange = viewModel::onDesignChange,
        onAkzentChange = viewModel::onAkzentChange,
        onStangenGewichtChange = viewModel::onStangenGewichtChange,
        onStandardPauseChange = viewModel::onStandardPauseChange,
        onSessionBenachrichtigungChange = viewModel::onSessionBenachrichtigungChange,
        gesundheitsBerechtigungen = viewModel.gesundheitsBerechtigungen,
        onGesundheitsBerechtigungen = viewModel::onGesundheitsBerechtigungen,
        onHealthConnectAusschalten = viewModel::onHealthConnectAusschalten,
        onHealthConnectAbgleichen = viewModel::onHealthConnectAbgleichen,
        onExport = viewModel::exportData,
        onImport = viewModel::importData,
        onAddDefaultExercises = viewModel::addDefaultExercises,
        onAlleDatenLoeschen = viewModel::alleDatenLoeschen,
        onMessageShown = viewModel::onMessageShown,
        onNavigateBack = onNavigateBack,
        onOpenProfil = onOpenProfil,
        onOpenOrte = onOpenOrte,
        onOpenQuellen = onOpenQuellen,
    )
}
