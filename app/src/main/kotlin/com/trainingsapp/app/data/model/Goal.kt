package com.trainingsapp.app.data.model

import java.time.Instant
import java.time.LocalDate

data class Goal(
    val id: Long = 0,
    val titel: String,
    val typ: GoalTyp,
    val zielwert: Double,
    val startwert: Double,
    val einheit: String,
    val exerciseId: Long? = null,
    val richtung: GoalRichtung = GoalRichtung.AUFWAERTS,
    val aktuellerWertManuell: Double? = null,
    val zieldatum: LocalDate? = null,
    val notizen: String? = null,
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    val aktualisiertAm: Instant = Instant.now(),
)
