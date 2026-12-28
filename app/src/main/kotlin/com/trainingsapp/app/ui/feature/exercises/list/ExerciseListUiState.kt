package com.trainingsapp.app.ui.feature.exercises.list

import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup

sealed interface ExerciseListUiState {
    data object Loading : ExerciseListUiState
    data class Success(
        val exercises: List<Exercise>,
        val searchQuery: String = "",
        val selectedMuscleGroup: MuscleGroup? = null,
        /** Der gewählte Ort — null, solange keiner gewählt ist (dann gibt es auch den Filter nicht). */
        val ort: Location? = null,
        val nurAmOrt: Boolean = false,
    ) : ExerciseListUiState
}
