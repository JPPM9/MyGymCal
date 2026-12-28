package com.trainingsapp.app.ui.feature.calories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
fun CaloriesRoute(
    onOpenBodyMetrics: () -> Unit,
    onOpenGoals: () -> Unit,
    umschalter: @Composable () -> Unit = {},
    viewModel: CaloriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    CaloriesScreen(
        uiState = uiState,
        onFormChange = viewModel::updateForm,
        onGeschlechtChange = viewModel::onGeschlechtChange,
        onBerufChange = viewModel::onBerufChange,
        onAddActivity = viewModel::addActivity,
        onDeleteActivity = viewModel::deleteActivity,
        onZielAuswaehlen = viewModel::onZielAuswaehlen,
        onVorschlagUebernehmen = viewModel::onVorschlagUebernehmen,
        onAnpassungZuruecknehmen = viewModel::onAnpassungZuruecknehmen,
        onOpenBodyMetrics = onOpenBodyMetrics,
        onOpenGoals = onOpenGoals,
        umschalter = umschalter,
    )
}
