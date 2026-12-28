package com.trainingsapp.app.data.model

import java.time.Instant
import java.time.LocalDate

data class BodyMetricEntry(
    val id: Long = 0,
    val datum: LocalDate,
    val gewichtKg: Double? = null,
    val koerperfettProzent: Double? = null,
    val muskelmasseKg: Double? = null,
    val bauchumfangCm: Double? = null,
    val brustumfangCm: Double? = null,
    val armumfangCm: Double? = null,
    val oberschenkelumfangCm: Double? = null,
    val wadenumfangCm: Double? = null,
    val hueftumfangCm: Double? = null,
    val schulterumfangCm: Double? = null,
    val quelle: BodyMetricQuelle = BodyMetricQuelle.MANUELL,
    val notizen: String? = null,
    val erstelltAm: Instant = Instant.now(),
)
