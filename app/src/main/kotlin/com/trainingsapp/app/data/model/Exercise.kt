package com.trainingsapp.app.data.model

import java.time.Instant

data class Exercise(
    val id: Long = 0,
    val name: String,
    val muskelgruppe: MuscleGroup,
    val untergruppe: String? = null,
    val kategorie: ExerciseCategory,
    val notizen: String? = null,
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    /** Sekunden statt Wiederholungen (Plank, Cardio). */
    val istZeitbasiert: Boolean = false,
    /** Womit die Übung gemacht wird; null = unbekannt. */
    val geraet: Geraet? = null,
    /** Schrittweise Anleitung aus dem Katalog (englisch); null bei selbst angelegten Übungen. */
    val anleitung: String? = null,
    /** ID im Katalog, damit eine Übung nicht doppelt übernommen wird; null bei selbst angelegten Übungen. */
    val katalogId: String? = null,
)
