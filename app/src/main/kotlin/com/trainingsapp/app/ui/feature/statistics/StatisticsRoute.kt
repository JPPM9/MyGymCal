package com.trainingsapp.app.ui.feature.statistics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
fun StatisticsRoute(
    onStartTraining: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenUebung: (Long) -> Unit,
    umschalter: @Composable () -> Unit = {},
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val wochenanalyse by viewModel.wochenanalyse.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    StatisticsScreen(
        uiState = uiState,
        wochenanalyse = wochenanalyse,
        onZeitraumChange = viewModel::onZeitraumChange,
        onUebungAuswaehlen = viewModel::onUebungAuswaehlen,
        onStartTraining = onStartTraining,
        onOpenBodyMetrics = onOpenBodyMetrics,
        onOpenGoals = onOpenGoals,
        onOpenUebung = onOpenUebung,
        umschalter = umschalter,
        onSatzUebernehmen = viewModel::onSatzUebernehmen,
        onSatzZuruecknehmen = viewModel::onSatzZuruecknehmen,
        onLeichteWocheStarten = viewModel::onLeichteWocheStarten,
        onLeichteWocheBeenden = viewModel::onLeichteWocheBeenden,
        onLeichteWocheVerschieben = viewModel::onLeichteWocheVerschieben,
    )
}
