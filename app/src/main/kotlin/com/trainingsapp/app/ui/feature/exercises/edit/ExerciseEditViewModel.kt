package com.trainingsapp.app.ui.feature.exercises.edit

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Geraet
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.domain.session.DoppeltippSperre
import android.os.SystemClock
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExerciseEditViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val exerciseId: Long? = savedStateHandle.get<Long>("exerciseId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(ExerciseEditUiState(id = exerciseId))
    val uiState: StateFlow<ExerciseEditUiState> = _uiState.asStateFlow()

    init {
        exerciseId?.let { id ->
            viewModelScope.launch {
                exerciseRepository.getById(id)?.let { exercise ->
                    _uiState.update {
                        it.copy(
                            name = exercise.name,
                            muskelgruppe = exercise.muskelgruppe,
                            untergruppe = exercise.untergruppe.orEmpty(),
                            kategorie = exercise.kategorie,
                            notizen = exercise.notizen.orEmpty(),
                            istZeitbasiert = exercise.istZeitbasiert,
                            geraet = exercise.geraet,
                            anleitung = exercise.anleitung,
                            katalogId = exercise.katalogId,
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onMuscleGroupChange(value: MuscleGroup) = _uiState.update { it.copy(muskelgruppe = value) }
    fun onSubGroupChange(value: String) = _uiState.update { it.copy(untergruppe = value) }
    fun onCategoryChange(value: ExerciseCategory) = _uiState.update { it.copy(kategorie = value) }
    fun onNotesChange(value: String) = _uiState.update { it.copy(notizen = value) }
    fun onZeitbasiertChange(value: Boolean) = _uiState.update { it.copy(istZeitbasiert = value) }
    fun onGeraetChange(value: Geraet?) = _uiState.update { it.copy(geraet = value) }

    /** Ein Doppeltipp auf „Speichern“ würde sonst zwei Einträge anlegen. */
    private val speicherSperre = DoppeltippSperre()

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.update { it.copy(nameError = tr("Name darf nicht leer sein", "The name must not be empty")) }
            return
        }
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            exerciseRepository.upsert(
                Exercise(
                    id = state.id ?: 0,
                    name = state.name.trim(),
                    muskelgruppe = state.muskelgruppe,
                    untergruppe = state.untergruppe.trim().ifBlank { null },
                    kategorie = state.kategorie,
                    notizen = state.notizen.trim().ifBlank { null },
                    istZeitbasiert = state.istZeitbasiert,
                    geraet = state.geraet,
                    anleitung = state.anleitung,
                    katalogId = state.katalogId,
                ),
            )
            _uiState.update { it.copy(isLoading = false, isSaved = true) }
        }
    }
}
