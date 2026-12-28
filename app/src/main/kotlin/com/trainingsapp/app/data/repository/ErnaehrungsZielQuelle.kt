package com.trainingsapp.app.data.repository

import com.trainingsapp.app.domain.calories.CalorieCalculator
import com.trainingsapp.app.domain.nutrition.TagesZiel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Richtwert und Körpergewicht für Auswertungen der Ernährung (Statistik, Wochenrückblick). Der Richtwert ist der
 * Wochendurchschnitt des im Kalorienrechner gewählten Ziels — ohne Aufteilung in Trainings- und Ruhetage.
 */
class ErnaehrungsZielQuelle @Inject constructor(
    userProfileRepository: UserProfileRepository,
    bodyMetricRepository: BodyMetricRepository,
) {
    val tagesZiel: Flow<TagesZiel?> = combine(
        userProfileRepository.observeProfile(),
        userProfileRepository.observeActivities(),
    ) { profile, aktivitaeten ->
        val empfehlung = profile?.let { CalorieCalculator.calculate(it, aktivitaeten) }
            ?.ziele?.firstOrNull { it.ziel == profile.aktivesZiel }
        empfehlung?.let { TagesZiel(it.kalorien, it.proteinGramm, it.fettGramm, it.kohlenhydrateGramm) }
    }

    /** Das zuletzt gemessene Gewicht aus den Körperdaten, sonst das Gewicht aus dem Profil. */
    val koerpergewichtKg: Flow<Double?> = combine(
        bodyMetricRepository.observeAll(),
        userProfileRepository.observeProfile(),
    ) { messungen, profile ->
        messungen.filter { it.gewichtKg != null }.maxByOrNull { it.datum }?.gewichtKg ?: profile?.gewichtKg
    }
}
