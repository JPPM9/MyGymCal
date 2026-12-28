package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.PlanExercise
import kotlin.math.roundToInt

/** Umfang einer Übung, soweit er für die Zeitschätzung zählt. */
data class UebungsUmfang(
    val saetze: Int,
    val pausenSekunden: Int?,
    /** Sprünge, Sprints und Läufe brauchen weniger Geräte-Aufbau, dafür Einlaufen oder längere Sätze. */
    val aufbauSekunden: Int = DauerSchaetzer.UEBUNG_SEKUNDEN,
    val satzSekunden: Int = DauerSchaetzer.SATZ_SEKUNDEN,
)

fun PlanExercise.umfang() = FussballPlan.umfang(exercise.name, zielSaetze ?: DauerSchaetzer.STANDARD_SAETZE, pausenSekunden)

/**
 * Schätzt die Dauer einer Einheit so, wie sie der Trainings-Timer misst (Start bis letzter Satz):
 * je Übung Wechsel, Einstellen und Aufwärmen, je Satz die Ausführung, zwischen den Sätzen die Pause.
 * Die Richtwerte gelten für ein durchschnittliches Tempo; [Tempo.faktor] passt sie an das eigene an.
 */
object DauerSchaetzer {
    /** Ausführung plus Loggen. */
    const val SATZ_SEKUNDEN = 45
    /** Gerät wechseln, Gewicht einstellen, ein bis zwei Aufwärmsätze. */
    const val UEBUNG_SEKUNDEN = 180
    /** Auch ohne Pausen-Timer im Plan wird pausiert. */
    const val STANDARD_PAUSE_SEKUNDEN = 90
    /** Für Planübungen ohne Satzvorgabe. */
    const val STANDARD_SAETZE = 3

    fun sekunden(uebungen: List<UebungsUmfang>, tempoFaktor: Double = 1.0): Int =
        (uebungen.filter { it.saetze > 0 }.sumOf(::rohSekunden) * tempoFaktor).roundToInt()

    fun minuten(uebungen: List<UebungsUmfang>, tempoFaktor: Double = 1.0): Int =
        (sekunden(uebungen, tempoFaktor) / 60.0).roundToInt()

    private fun rohSekunden(uebung: UebungsUmfang): Int =
        uebung.aufbauSekunden + uebung.saetze * uebung.satzSekunden +
            (uebung.saetze - 1) * (uebung.pausenSekunden ?: STANDARD_PAUSE_SEKUNDEN)
}

/** Ein abgeschlossenes Training, reduziert auf das, was die Tempo-Messung braucht. */
data class TrainingsMessung(val dauerSekunden: Int, val uebungen: List<UebungsUmfang>)

/**
 * Verhältnis echte ÷ geschätzte Dauer. Unter [TrainingsTempo.MIN_TRAININGS] Messungen bleibt es
 * bei den Richtwerten (Faktor 1), [trainings] zählt trotzdem mit — für den Hinweis in der UI.
 */
data class Tempo(val faktor: Double, val trainings: Int) {
    val istPersoenlich: Boolean get() = trainings >= TrainingsTempo.MIN_TRAININGS
}

object TrainingsTempo {
    const val MIN_TRAININGS = 3
    private const val MAX_TRAININGS = 10
    private const val MIN_SAETZE = 4
    private val PLAUSIBLE_DAUER = 10 * 60..3 * 60 * 60

    val RICHTWERT = Tempo(1.0, 0)

    /**
     * Median über die letzten Trainings (neueste zuerst übergeben). Sehr kurze oder offen
     * vergessene Einheiten fallen raus; der Faktor ist begrenzt, damit ein Ausreißer-Tag
     * keine absurden Pläne erzeugt.
     */
    fun berechne(messungen: List<TrainingsMessung>): Tempo {
        val verhaeltnisse = messungen
            .filter { it.uebungen.sumOf { u -> u.saetze } >= MIN_SAETZE && it.dauerSekunden in PLAUSIBLE_DAUER }
            .take(MAX_TRAININGS)
            .map { it.dauerSekunden.toDouble() / DauerSchaetzer.sekunden(it.uebungen) }
        if (verhaeltnisse.size < MIN_TRAININGS) return Tempo(1.0, verhaeltnisse.size)
        return Tempo(median(verhaeltnisse).coerceIn(0.6, 1.8), verhaeltnisse.size)
    }

    private fun median(werte: List<Double>): Double {
        val sortiert = werte.sorted()
        val mitte = sortiert.size / 2
        return if (sortiert.size % 2 == 1) sortiert[mitte] else (sortiert[mitte - 1] + sortiert[mitte]) / 2
    }
}
