package com.trainingsapp.app.ui.feature.exercises.list

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.LocationRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExerciseListViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    locationRepository: LocationRepository,
    trainingPreferencesRepository: TrainingPreferencesRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedMuscleGroup = MutableStateFlow<MuscleGroup?>(null)
    private val nurAmOrt = MutableStateFlow(false)

    private val aktuellerOrt = combine(
        locationRepository.observeAll(),
        trainingPreferencesRepository.aktuellerOrtId,
    ) { orte, id -> orte.firstOrNull { it.id == id } }

    val uiState: StateFlow<ExerciseListUiState> = combine(
        exerciseRepository.observeActive(),
        searchQuery,
        selectedMuscleGroup,
        aktuellerOrt,
        nurAmOrt,
    ) { exercises, query, group, ort, amOrt ->
        val filtered = exercises.filter { exercise ->
            (query.isBlank() || (exercise.name.contains(query, ignoreCase = true) || standardText(exercise.name).contains(query, ignoreCase = true))) &&
                (group == null || exercise.muskelgruppe == group) &&
                (!amOrt || ort == null || ort.erlaubt(exercise))
        }
        ExerciseListUiState.Success(filtered, query, group, ort, nurAmOrt = amOrt && ort != null)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseListUiState.Loading,
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onNurAmOrtChange() {
        nurAmOrt.value = !nurAmOrt.value
    }

    fun onMuscleGroupFilterChange(group: MuscleGroup?) {
        selectedMuscleGroup.value = if (selectedMuscleGroup.value == group) null else group
    }

    fun deleteOrArchive(exercise: Exercise, onResult: (archived: Boolean) -> Unit) {
        viewModelScope.launch {
            if (exerciseRepository.canDelete(exercise.id)) {
                exerciseRepository.delete(exercise)
                onResult(false)
            } else {
                exerciseRepository.archive(exercise.id)
                onResult(true)
            }
        }
    }
}
