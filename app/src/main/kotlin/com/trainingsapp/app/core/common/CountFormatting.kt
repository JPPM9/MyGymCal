package com.trainingsapp.app.core.common

/** Anzahl mit korrekt gebeugtem Nomen: "1 Satz", "3 Sätze". */
fun Int.saetzeText(): String = tr("$this ${if (this == 1) "Satz" else "Sätze"}", "$this ${if (this == 1) "set" else "sets"}")

/** "1 Training", "3 Trainings". */
fun Int.trainingsText(): String = tr("$this ${if (this == 1) "Training" else "Trainings"}", "$this ${if (this == 1) "workout" else "workouts"}")

/** Satzanzahl mit passendem Verb: "1 Satz wird", "3 Sätze werden". */
fun Int.saetzeMitVerb(singular: String, plural: String): String =
    "${saetzeText()} ${if (this == 1) singular else plural}"
