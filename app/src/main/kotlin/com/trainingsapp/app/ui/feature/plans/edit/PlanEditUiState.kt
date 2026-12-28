package com.trainingsapp.app.ui.feature.plans.edit

import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.Weekday

data class PlanEditUiState(
    val id: Long? = null,
    val name: String = "",
    val beschreibung: String = "",
    val notizen: String = "",
    val wochentage: Set<Weekday> = emptySet(),
    /** Teil der Rotation (A → B → C) statt fester Wochentage. */
    val inRotation: Boolean = false,
    val exercises: List<PlanExercise> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val nameError: String? = null,
    val showExercisePicker: Boolean = false,
    val selectionModeActive: Boolean = false,
    val selectedForSuperset: Set<Long> = emptySet(),
) {
    val isNew: Boolean get() = id == null
}
