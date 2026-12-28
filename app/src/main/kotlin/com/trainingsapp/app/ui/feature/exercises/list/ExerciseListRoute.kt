package com.trainingsapp.app.ui.feature.exercises.list

import com.trainingsapp.app.ui.feature.exercises.katalog.KatalogViewModel
import com.trainingsapp.app.ui.feature.exercises.katalog.KatalogSheet
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ExerciseListRoute(
    onAddExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
    umschalter: @Composable () -> Unit = {},
    viewModel: ExerciseListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var katalogOffen by remember { mutableStateOf(false) }
    ExerciseListScreen(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onMuscleGroupFilterChange = viewModel::onMuscleGroupFilterChange,
        onNurAmOrtChange = viewModel::onNurAmOrtChange,
        onAddExercise = onAddExercise,
        onOpenKatalog = { katalogOffen = true },
        onEditExercise = onEditExercise,
        onDeleteExercise = viewModel::deleteOrArchive,
        umschalter = umschalter,
    )
    if (katalogOffen) {
        val katalogViewModel: KatalogViewModel = hiltViewModel()
        val katalog by katalogViewModel.uiState.collectAsState()
        KatalogSheet(
            uiState = katalog,
            onSucheChange = katalogViewModel::onSucheChange,
            onGruppeChange = katalogViewModel::onGruppeChange,
            onHinzufuegen = katalogViewModel::hinzufuegen,
            onDismiss = { katalogOffen = false },
        )
    }
}
