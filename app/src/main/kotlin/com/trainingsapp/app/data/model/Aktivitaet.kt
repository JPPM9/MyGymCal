package com.trainingsapp.app.data.model

import java.time.Instant
import java.time.LocalDate

/** Eine ausgeführte Aktivität an einem Tag (Joggen, Fußball …) — Grundlage des Tagesverbrauchs. */
data class Aktivitaet(
    val id: Long = 0,
    val datum: LocalDate,
    val sportart: Sportart,
    val minuten: Int,
    val distanzKm: Double? = null,
    val intensitaet: Intensitaet = Intensitaet.MODERAT,
    /** Eigene kcal-Angabe; null = aus MET geschätzt. */
    val kcal: Int? = null,
    val notiz: String? = null,
    val erstelltAm: Instant = Instant.now(),
)
