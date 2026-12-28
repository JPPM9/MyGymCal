package com.trainingsapp.app.ui.feature.goals.edit

import com.trainingsapp.app.core.common.formatOrEmpty
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import java.time.LocalDate

data class GoalEditForm(
    val titel: String = "",
    val typ: GoalTyp = GoalTyp.KOERPERGEWICHT,
    val zielwert: String = "",
    val einheit: String = "kg",
    val exercise: Exercise? = null,
    val richtung: GoalRichtung = GoalRichtung.ABWAERTS,
    /** Nur für Typ MANUELL: aktueller Wert, der auch als Startwert bei Neuanlage dient. */
    val aktuellerWertManuell: String = "",
    val zieldatum: LocalDate? = null,
    val notizen: String = "",
)

data class GoalEditUiState(
    val isNew: Boolean = true,
    val form: GoalEditForm = GoalEditForm(),
    /** Bei bestehenden Zielen der unveränderliche Startwert — wird nie neu berechnet,
     * damit der Fortschritt nicht nachträglich "frisiert" werden kann. */
    val existingStartwert: Double? = null,
    val fehler: String? = null,
    val isSaved: Boolean = false,
)

fun defaultEinheitFor(typ: GoalTyp): String = when (typ) {
    GoalTyp.KOERPERGEWICHT -> "kg"
    GoalTyp.KOERPERFETT -> "%"
    GoalTyp.UEBUNGS_PR -> "kg"
    GoalTyp.MANUELL -> ""
}

fun defaultRichtungFor(typ: GoalTyp): GoalRichtung = when (typ) {
    GoalTyp.KOERPERGEWICHT -> GoalRichtung.ABWAERTS
    GoalTyp.KOERPERFETT -> GoalRichtung.ABWAERTS
    GoalTyp.UEBUNGS_PR -> GoalRichtung.AUFWAERTS
    GoalTyp.MANUELL -> GoalRichtung.AUFWAERTS
}

fun Goal.toForm(exercise: Exercise?): GoalEditForm = GoalEditForm(
    titel = titel,
    typ = typ,
    zielwert = zielwert.formatOrEmpty(),
    einheit = einheit,
    exercise = exercise,
    richtung = richtung,
    aktuellerWertManuell = aktuellerWertManuell.formatOrEmpty(),
    zieldatum = zieldatum,
    notizen = notizen.orEmpty(),
)
