package com.trainingsapp.app.domain.calories

/** Noch offene kcal des Tages: Ziel minus Gegessenes. Negativ heißt über dem Richtwert (neutral, kein Fehler). */
fun kcalOffen(ziel: Int, gegessen: Int): Int = ziel - gegessen
