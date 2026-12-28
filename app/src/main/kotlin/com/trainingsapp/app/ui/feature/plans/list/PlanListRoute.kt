package com.trainingsapp.app.ui.feature.plans.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.ui.feature.session.common.OpenSessionConflictDialog

@Composable
fun PlanListRoute(
    onAddPlan: (altePlaeneArchivieren: Boolean) -> Unit,
    onEditPlan: (Long) -> Unit,
    onSessionStarted: (Long) -> Unit,
    onOpenSuggestions: () -> Unit,
    umschalter: @Composable () -> Unit = {},
    viewModel: PlanListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val startKonflikt by viewModel.startKonflikt.collectAsState()
    PlanListScreen(
        uiState = uiState,
        onAddPlan = onAddPlan,
        onEditPlan = onEditPlan,
        onDuplicatePlan = viewModel::duplicate,
        onDeletePlan = viewModel::delete,
        onRestorePlan = viewModel::wiederherstellen,
        onStartSession = { plan -> viewModel.startSession(plan, onSessionStarted) },
        onOpenSuggestions = onOpenSuggestions,
        umschalter = umschalter,
    )
    startKonflikt?.let { konflikt ->
        OpenSessionConflictDialog(
            konflikt = konflikt,
            onFortsetzen = { viewModel.continueOpenSession(onSessionStarted) },
            onSpeichernUndNeuStarten = { viewModel.saveOpenSessionAndStart(onSessionStarted) },
            onVerwerfenUndNeuStarten = { viewModel.discardOpenSessionAndStart(onSessionStarted) },
            onAbbrechen = viewModel::cancelStart,
        )
    }
}
