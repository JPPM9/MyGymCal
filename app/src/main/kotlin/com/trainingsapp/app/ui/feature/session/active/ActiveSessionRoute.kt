package com.trainingsapp.app.ui.feature.session.active

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ActiveSessionRoute(
    onSessionFinished: () -> Unit,
    viewModel: ActiveSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    ActiveSessionScreen(
        uiState = uiState,
        onLogSet = viewModel::logSet,
        onDeleteSet = viewModel::deleteSet,
        onEditSet = viewModel::aendereSatz,
        onDuplicateSet = viewModel::dupliziereSatz,
        onTauscheUebung = viewModel::tauscheUebung,
        onEntferneUebung = viewModel::entferneUebung,
        onFuegeUebungHinzu = viewModel::fuegeUebungHinzu,
        onSchliesseUebungAb = viewModel::schliesseUebungAb,
        onUebungRueckgaengig = viewModel::macheUebungsAktionRueckgaengig,
        onClearSprungZiel = viewModel::clearSprungZiel,
        onClearUebungsAktion = viewModel::clearUebungsAktion,
        onSatzAktionRueckgaengig = viewModel::macheSatzAktionRueckgaengig,
        onClearSatzAktion = viewModel::clearSatzAktion,
        onAlsAufwaermsaetze = viewModel::markiereAlsAufwaermsaetze,
        onKeineAufwaermsaetze = viewModel::bestaetigeArbeitssaetze,
        onFinishSession = viewModel::finishSession,
        onDiscardSession = { viewModel.discardSession(onDiscarded = onSessionFinished) },
        onSessionFinished = onSessionFinished,
        onNavigateBack = onSessionFinished,
        onClearNeuerPr = viewModel::clearNeuerPr,
        onSkipRestTimer = viewModel::skipRestTimer,
        onExtendRestTimer = viewModel::extendRestTimer,
        onBenachrichtigungErlaubt = viewModel::onBenachrichtigungErlaubt,
        onBenachrichtigungGefragt = viewModel::benachrichtigungGefragt,
    )
}
