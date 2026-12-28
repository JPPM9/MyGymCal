package com.trainingsapp.app.ui.feature.exercises.edit

import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup

data class ExerciseEditUiState(
    val id: Long? = null,
    val name: String = "",
    val muskelgruppe: MuscleGroup = MuscleGroup.GANZKOERPER,
    val untergruppe: String = "",
    val kategorie: ExerciseCategory = ExerciseCategory.FREIHANTEL,
    val notizen: String = "",
    val istZeitbasiert: Boolean = false,
    /** Womit die Übung gemacht wird; null = unbekannt (wird am Ort nie ausgeblendet). */
    val geraet: Geraet? = null,
    /** Aus dem Katalog; wird beim Speichern unverändert zurückgeschrieben. */
    val anleitung: String? = null,
    val katalogId: String? = null,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val nameError: String? = null,
) {
    val isNew: Boolean get() = id == null
}
