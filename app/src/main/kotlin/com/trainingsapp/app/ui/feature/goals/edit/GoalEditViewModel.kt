package com.trainingsapp.app.ui.feature.goals.edit

import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.domain.session.DoppeltippSperre
import android.os.SystemClock
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.GoalRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.trainingsapp.app.domain.goals.GoalProgressCalculator
import javax.inject.Inject

@HiltViewModel
class GoalEditViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val exerciseRepository: ExerciseRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val goalId: Long? = savedStateHandle.get<Long>("goalId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(GoalEditUiState(isNew = goalId == null))
    val uiState: StateFlow<GoalEditUiState> = _uiState.asStateFlow()

    val availableExercises: StateFlow<List<Exercise>> = exerciseRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        goalId?.let { id ->
            viewModelScope.launch {
                goalRepository.getById(id)?.let { goal ->
                    val exercise = goal.exerciseId?.let { exerciseRepository.getById(it) }
                    _uiState.update {
                        it.copy(form = goal.toForm(exercise), existingStartwert = goal.startwert)
                    }
                }
            }
        }
    }

    fun onTitelChange(value: String) = updateForm { it.copy(titel = value) }

    fun onTypChange(typ: GoalTyp) = updateForm {
        it.copy(typ = typ, einheit = defaultEinheitFor(typ), richtung = defaultRichtungFor(typ))
    }

    fun onZielwertChange(value: String) = updateForm { it.copy(zielwert = value) }
    fun onEinheitChange(value: String) = updateForm { it.copy(einheit = value) }
    fun onExerciseChange(exercise: Exercise) = updateForm { it.copy(exercise = exercise) }
    fun onRichtungChange(richtung: GoalRichtung) = updateForm { it.copy(richtung = richtung) }
    fun onAktuellerWertManuellChange(value: String) = updateForm { it.copy(aktuellerWertManuell = value) }
    fun onZieldatumChange(datum: LocalDate?) = updateForm { it.copy(zieldatum = datum) }
    fun onNotizenChange(value: String) = updateForm { it.copy(notizen = value) }

    private fun updateForm(transform: (GoalEditForm) -> GoalEditForm) {
        _uiState.update { it.copy(form = transform(it.form), fehler = null) }
    }

    /** Ein Doppeltipp auf „Speichern“ würde sonst zwei Einträge anlegen. */
    private val speicherSperre = DoppeltippSperre()

    fun save() {
        val state = _uiState.value
        val form = state.form
        val zielwert = form.zielwert.parseGermanDouble()
        if (form.titel.isBlank() || zielwert == null) {
            _uiState.update { it.copy(fehler = tr("Titel und Zielwert sind erforderlich", "Title and target value are required")) }
            return
        }
        if (form.typ == GoalTyp.UEBUNGS_PR && form.exercise == null) {
            _uiState.update { it.copy(fehler = tr("Bitte eine Übung auswählen", "Please choose an exercise")) }
            return
        }
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return

        viewModelScope.launch {
            val startwert = state.existingStartwert ?: captureStartwert(form)
            val goal = Goal(
                id = goalId ?: 0,
                titel = form.titel.trim(),
                typ = form.typ,
                zielwert = zielwert,
                startwert = startwert,
                einheit = form.einheit,
                exerciseId = form.exercise?.id,
                richtung = form.richtung,
                aktuellerWertManuell = if (form.typ == GoalTyp.MANUELL) {
                    form.aktuellerWertManuell.parseGermanDouble() ?: startwert
                } else {
                    null
                },
                zieldatum = form.zieldatum,
                notizen = form.notizen.trim().ifBlank { null },
            )
            goalRepository.upsert(goal)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    private suspend fun captureStartwert(form: GoalEditForm): Double = when (form.typ) {
        GoalTyp.KOERPERGEWICHT -> GoalProgressCalculator.neuesterWert(bodyMetricRepository.observeAll().first()) { it.gewichtKg } ?: 0.0
        GoalTyp.KOERPERFETT ->
            GoalProgressCalculator.neuesterWert(bodyMetricRepository.observeAll().first()) { it.koerperfettProzent } ?: 0.0
        GoalTyp.UEBUNGS_PR -> {
            val exerciseId = form.exercise?.id
            if (exerciseId == null) {
                0.0
            } else {
                workoutSessionRepository.getSetsForCompletedSessions()
                    .filter { it.satzTyp.zaehltFuerPr && it.exerciseId == exerciseId }
                    .maxByOrNull { it.gewichtKg }?.gewichtKg ?: 0.0
            }
        }
        GoalTyp.MANUELL -> form.aktuellerWertManuell.parseGermanDouble() ?: 0.0
    }

    fun delete() {
        val id = goalId ?: return
        viewModelScope.launch {
            goalRepository.getById(id)?.let { goalRepository.delete(it) }
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
