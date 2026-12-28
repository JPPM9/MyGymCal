package com.trainingsapp.app.ui.feature.plans.edit

import com.trainingsapp.app.core.common.tr
import kotlinx.coroutines.flow.combine
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.domain.plans.TrainingsTempoQuelle
import com.trainingsapp.app.domain.plans.TrainingsTempo
import com.trainingsapp.app.domain.plans.Tempo
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlanEditViewModel @Inject constructor(
    private val trainingPlanRepository: TrainingPlanRepository,
    private val exerciseRepository: ExerciseRepository,
    tempoQuelle: TrainingsTempoQuelle,
    locationRepository: LocationRepository,
    trainingPreferencesRepository: TrainingPreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val planId: Long? = savedStateHandle.get<Long>("planId")?.takeIf { it > 0 }
    private val altePlaeneArchivieren = planId == null && savedStateHandle.get<Boolean>("altePlaeneArchivieren") == true
    private var tempIdCounter = -1L

    private val _uiState = MutableStateFlow(PlanEditUiState(id = planId, isLoading = planId != null))
    val uiState: StateFlow<PlanEditUiState> = _uiState.asStateFlow()

    val tempo: StateFlow<Tempo> = tempoQuelle.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainingsTempo.RICHTWERT)

    val aktuellerOrt: StateFlow<Location?> = combine(
        locationRepository.observeAll(),
        trainingPreferencesRepository.aktuellerOrtId,
    ) { orte, id -> orte.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val availableExercises: StateFlow<List<Exercise>> = exerciseRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        planId?.let { id ->
            viewModelScope.launch {
                val detail = trainingPlanRepository.observePlanDetail(id).first()
                detail?.let {
                    _uiState.update { state ->
                        state.copy(
                            name = it.plan.name,
                            beschreibung = it.plan.beschreibung.orEmpty(),
                            notizen = it.plan.notizen.orEmpty(),
                            wochentage = it.plan.wochentage,
                            inRotation = it.plan.inRotation,
                            exercises = it.exercises,
                            isLoading = false,
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onBeschreibungChange(value: String) = _uiState.update { it.copy(beschreibung = value) }
    fun onNotizenChange(value: String) = _uiState.update { it.copy(notizen = value) }

    // Feste Wochentage und Rotation schließen sich aus: Wer einen Tag wählt, verlässt die Rotation —
    // und umgekehrt.
    fun onWeekdayToggle(day: Weekday) = _uiState.update { state ->
        val newDays = if (day in state.wochentage) state.wochentage - day else state.wochentage + day
        state.copy(wochentage = newDays, inRotation = false)
    }

    fun onRotationToggle() = _uiState.update { state ->
        if (state.inRotation) state.copy(inRotation = false) else state.copy(inRotation = true, wochentage = emptySet())
    }

    fun onShowExercisePicker(show: Boolean) = _uiState.update { it.copy(showExercisePicker = show) }

    fun addExercise(exercise: Exercise) = _uiState.update { state ->
        val newItem = PlanExercise(
            id = tempIdCounter--,
            planId = state.id ?: 0,
            exercise = exercise,
            reihenfolge = state.exercises.size,
        )
        state.copy(exercises = state.exercises + newItem, showExercisePicker = false)
    }

    fun removeExercise(item: PlanExercise) = _uiState.update { state ->
        state.copy(exercises = state.exercises.filterNot { it.id == item.id }.reindexed())
    }

    /** Verschiebt die Übung mit fromId an die Position der Übung mit toId (Drag & Drop). */
    fun moveExercise(fromId: Long, toId: Long) = _uiState.update { state ->
        val list = state.exercises.toMutableList()
        val fromIndex = list.indexOfFirst { it.id == fromId }
        val toIndex = list.indexOfFirst { it.id == toId }
        if (fromIndex == -1 || toIndex == -1 || fromIndex == toIndex) return@update state
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        state.copy(exercises = list.reindexed())
    }

    fun updateZielSaetze(item: PlanExercise, value: String) = updateExercise(item.copy(zielSaetze = value.toIntOrNull()))
    fun updateZielWiederholungen(item: PlanExercise, value: String) = updateExercise(item.copy(zielWiederholungen = value.ifBlank { null }))
    fun updateExerciseNotes(item: PlanExercise, value: String) = updateExercise(item.copy(notizen = value.ifBlank { null }))

    /** Leeres Feld oder 0 schaltet den Pausen-Timer für diese Übung aus. */
    fun updatePausenSekunden(item: PlanExercise, value: String) =
        updateExercise(item.copy(pausenSekunden = value.toIntOrNull()?.takeIf { it > 0 }))

    private fun updateExercise(updated: PlanExercise) = _uiState.update { state ->
        state.copy(exercises = state.exercises.map { if (it.id == updated.id) updated else it })
    }

    fun toggleSelectionMode() = _uiState.update {
        it.copy(selectionModeActive = !it.selectionModeActive, selectedForSuperset = emptySet())
    }

    fun toggleSelectedForSuperset(item: PlanExercise) = _uiState.update { state ->
        val newSelection = if (item.id in state.selectedForSuperset) {
            state.selectedForSuperset - item.id
        } else {
            state.selectedForSuperset + item.id
        }
        state.copy(selectedForSuperset = newSelection)
    }

    fun confirmSupersetGrouping() = _uiState.update { state ->
        if (state.selectedForSuperset.size < 2) return@update state.copy(selectionModeActive = false, selectedForSuperset = emptySet())
        val nextGroup = (state.exercises.mapNotNull { it.supersatzGruppe }.maxOrNull() ?: 0) + 1
        val updated = state.exercises.map { planExercise ->
            if (planExercise.id in state.selectedForSuperset) planExercise.copy(supersatzGruppe = nextGroup) else planExercise
        }
        state.copy(exercises = updated, selectionModeActive = false, selectedForSuperset = emptySet())
    }

    fun removeFromSuperset(item: PlanExercise) = updateExercise(item.copy(supersatzGruppe = null))

    private fun List<PlanExercise>.reindexed(): List<PlanExercise> = mapIndexed { index, item -> item.copy(reihenfolge = index) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isSaved) return
        if (state.name.isBlank()) {
            _uiState.update { it.copy(nameError = tr("Name darf nicht leer sein", "The name must not be empty")) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                trainingPlanRepository.speicherePlanKomplett(
                    plan = TrainingPlan(
                        id = state.id ?: 0,
                        name = state.name.trim(),
                        beschreibung = state.beschreibung.trim().ifBlank { null },
                        notizen = state.notizen.trim().ifBlank { null },
                        wochentage = state.wochentage,
                        inRotation = state.inRotation,
                    ),
                    exercises = state.exercises,
                    altePlaeneArchivieren = altePlaeneArchivieren,
                )
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(isSaving = false) }
                throw e
            }
        }
    }
}
