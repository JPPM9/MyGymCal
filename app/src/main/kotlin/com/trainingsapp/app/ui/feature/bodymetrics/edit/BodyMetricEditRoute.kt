package com.trainingsapp.app.ui.feature.bodymetrics.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun BodyMetricEditRoute(
    onNavigateBack: () -> Unit,
    viewModel: BodyMetricEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    BodyMetricEditScreen(
        uiState = uiState,
        onDatumChange = viewModel::onDatumChange,
        onFormChange = viewModel::updateForm,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onNavigateBack = onNavigateBack,
    )
}
