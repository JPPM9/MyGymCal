package com.trainingsapp.app.domain.achievements

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatTausend
import kotlin.math.roundToInt

data class ErfolgsFortschritt(
    val aktuell: Int,
    val ziel: Int,
    val standText: String,
) {
    val anteil: Float get() = if (ziel <= 0) 0f else (aktuell.toFloat() / ziel).coerceIn(0f, 1f)
}

/** Reines Kotlin, keine Android-/Repository-Abhängigkeit — leicht einzeln testbar. */
object AchievementChecker {

    fun fortschritt(
        definition: AchievementDefinition,
        abgeschlosseneTrainings: Int,
        laengsteSerieJe: Int,
        anzahlUebungenMitPr: Int,
        gesamtvolumenKg: Double,
    ): ErfolgsFortschritt {
        val ziel = definition.zielwert
        val roh = when (definition.kategorie) {
            AchievementKategorie.TRAININGS -> abgeschlosseneTrainings
            AchievementKategorie.SERIE -> laengsteSerieJe
            AchievementKategorie.REKORDE -> anzahlUebungenMitPr
            AchievementKategorie.VOLUMEN -> gesamtvolumenKg.roundToInt()
        }.coerceAtLeast(0)
        val angezeigt = roh.coerceAtMost(ziel)
        val standText = when (definition.kategorie) {
            AchievementKategorie.TRAININGS -> "$angezeigt/$ziel ${if (ziel == 1) tr("Training", "workout") else tr("Trainings", "workouts")}"
            AchievementKategorie.SERIE -> "$angezeigt/$ziel ${if (ziel == 1) tr("Woche", "week") else tr("Wochen", "weeks")}"
            AchievementKategorie.REKORDE -> "$angezeigt/$ziel ${if (ziel == 1) tr("Übung", "exercise") else tr("Übungen", "exercises")}"
            AchievementKategorie.VOLUMEN -> "${angezeigt.formatTausend()} / ${ziel.formatTausend()} kg"
        }
        return ErfolgsFortschritt(aktuell = roh, ziel = ziel, standText = standText)
    }

    fun checkNewUnlocks(
        abgeschlosseneTrainings: Int,
        laengsteSerieJe: Int,
        anzahlUebungenMitPr: Int,
        gesamtvolumenKg: Double,
        bereitsFreigeschaltet: Set<String>,
    ): List<AchievementDefinition> = AchievementDefinitions.ALLE.filter { definition ->
        definition.id !in bereitsFreigeschaltet &&
            fortschritt(
                definition = definition,
                abgeschlosseneTrainings = abgeschlosseneTrainings,
                laengsteSerieJe = laengsteSerieJe,
                anzahlUebungenMitPr = anzahlUebungenMitPr,
                gesamtvolumenKg = gesamtvolumenKg,
            ).aktuell >= definition.zielwert
    }
}
