package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.BodyMetricEntry
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val KCAL_PRO_KG = 7700.0
const val KALIBRIERUNG_MIN_TAGE = 14
const val KALIBRIERUNG_MIN_EINTRAEGE = 5

/** Nur die letzten 4 Wochen zählen, sonst verfälscht z. B. eine frühere Aufbauphase den Trend. */
private const val FENSTER_TAGE = 28L
private const val MIN_ABWEICHUNG_KG_PRO_WOCHE = 0.1

/** Ein Vorschlag ändert höchstens so viel, alle übernommenen zusammen höchstens 500 kcal oder ein Fünftel des Verbrauchs. */
private const val MAX_SCHRITT_KCAL = 250
private const val MAX_ANPASSUNG_KCAL = 500

/** Ohne diesen Anteil an Tagebuchtagen und diese Nähe zum Richtwert sagt der Trend nichts über den Richtwert. */
private const val TAGEBUCH_MIN_ANTEIL = 0.8
/** Tage mit weniger als diesem Teil des Richtwerts gelten als unvollständig eingetragen. */
private const val TAGEBUCH_TAG_MIN = 0.5
private const val TAGEBUCH_TOLERANZ = 0.1

data class CalibrationResult(
    val ausreichendDaten: Boolean,
    val tatsaechlicheAenderungKgProWoche: Double? = null,
    val erwarteteAenderungKgProWoche: Double? = null,
    val abweichungKgProWoche: Double? = null,
    /** Vorschlag in kcal, auf 50 gerundet; null wenn Abweichung unterhalb der Rauschschwelle liegt. */
    val empfohleneKcalAnpassung: Int? = null,
    /** Der Trend weicht ab, aber die Messwerte schwanken zu stark für einen Vorschlag. */
    val zuUngenau: Boolean = false,
    val zeitraumTage: Int? = null,
    /** Tage im Zeitraum mit Einträgen im Tagebuch und deren Kalorien-Schnitt. */
    val tagebuchTage: Int = 0,
    val tagebuchSchnitt: Int? = null,
    /** Es gäbe einen Vorschlag, aber das Tagebuch ist zu lückenhaft bzw. liegt zu weit neben dem Richtwert. */
    val tagebuchZuDuenn: Boolean = false,
    val richtwertNichtGehalten: Boolean = false,
    /** Es gäbe einen Vorschlag, aber die Gesamtgrenze ist ausgeschöpft. */
    val grenzeErreicht: Boolean = false,
)

/**
 * Vergleicht den TATSÄCHLICHEN Gewichtstrend (aus Körperdaten) mit dem ERWARTETEN Trend,
 * der sich aus dem gewählten Kalorienziel gegenüber dem TDEE ergibt (7700-kcal-Regel).
 * Einen Vorschlag zum Übernehmen gibt es nur, wenn das Ernährungstagebuch zeigt, dass das Ziel ungefähr
 * eingehalten wurde. Gerechnet wird dann mit dem wirklich Gegessenen: Gegessen minus Gewichtstrend ergibt den
 * Verbrauch. Die Korrektur ist der Unterschied zur Schätzung [tdee] — egal, welches Ziel gewählt ist.
 */
object CalorieCalibration {

    fun calibrate(
        bodyMetrics: List<BodyMetricEntry>,
        /** Geschätzter Verbrauch OHNE übernommene Korrektur. */
        tdee: Int,
        /** Der Richtwert, der gerade gilt. */
        zielKalorien: Int,
        tagebuch: Map<LocalDate, Double>,
        bisherigeAnpassung: Int = 0,
        seit: LocalDate? = null,
    ): CalibrationResult {
        val gewichtsEintraege = bodyMetrics
            .filter { it.gewichtKg != null && (seit == null || it.datum >= seit) }
            .sortedBy { it.datum }

        if (gewichtsEintraege.isEmpty()) return CalibrationResult(ausreichendDaten = false)

        val letzter = gewichtsEintraege.last().datum
        val fenster = gewichtsEintraege.filter { it.datum >= letzter.minusDays(FENSTER_TAGE) }
        val erster = fenster.first().datum
        val zeitraumTage = ChronoUnit.DAYS.between(erster, letzter).toInt()

        if (zeitraumTage < KALIBRIERUNG_MIN_TAGE || fenster.size < KALIBRIERUNG_MIN_EINTRAEGE) {
            return CalibrationResult(ausreichendDaten = false, zeitraumTage = zeitraumTage)
        }

        // Ausgleichsgerade durch alle Messungen: einzelne Tageswerte schwanken durch Wasser und Verdauung.
        val tage = fenster.map { ChronoUnit.DAYS.between(erster, it.datum).toDouble() }
        val gewichte = fenster.map { it.gewichtKg!! }
        val tageMittel = tage.average()
        val gewichtMittel = gewichte.average()
        val streuungTage = tage.sumOf { (it - tageMittel) * (it - tageMittel) }
        val steigung = tage.indices.sumOf { (tage[it] - tageMittel) * (gewichte[it] - gewichtMittel) } / streuungTage
        val tatsaechlichProWoche = steigung * 7.0

        // Doppelter Standardfehler der Steigung: Kleinere Abweichungen können reine Schwankung sein.
        val restQuadrate = tage.indices.sumOf {
            val rest = gewichte[it] - gewichtMittel - steigung * (tage[it] - tageMittel)
            rest * rest
        }
        val unsicherheitProWoche = 2 * 7.0 * sqrt(restQuadrate / (fenster.size - 2) / streuungTage)

        // Ohne den letzten Tag: Was nach der letzten Messung gegessen wird, steckt nicht in ihr, und er ist oft unvollständig.
        val imZeitraum = tagebuch.filter { (tag, kcal) -> tag >= erster && tag < letzter && kcal >= TAGEBUCH_TAG_MIN * zielKalorien }.values
        val zuDuenn = imZeitraum.size < TAGEBUCH_MIN_ANTEIL * zeitraumTage
        val schnitt = imZeitraum.takeIf { it.isNotEmpty() }?.average()
        val nichtGehalten = !zuDuenn && schnitt != null && abs(schnitt - zielKalorien) > TAGEBUCH_TOLERANZ * zielKalorien
        val gegessen = schnitt?.takeIf { !zuDuenn } ?: zielKalorien.toDouble()

        val erwarteteAenderungProTag = (gegessen - (tdee + bisherigeAnpassung)) / KCAL_PRO_KG
        val erwartetProWoche = erwarteteAenderungProTag * 7.0

        val abweichungProWoche = tatsaechlichProWoche - erwartetProWoche

        val schritt = if (abs(abweichungProWoche) < max(MIN_ABWEICHUNG_KG_PRO_WOCHE, unsicherheitProWoche)) {
            0
        } else {
            val abweichungKcalProTag = abweichungProWoche * KCAL_PRO_KG / 7.0
            // Weicht der echte Trend vom erwarteten ab, wird das Ziel in die
            // GEGENGESETZTE Richtung der Abweichung korrigiert, um sich dem
            // erwarteten Trend wieder anzunähern (funktioniert für Cut und Bulk gleich,
            // da alles in vorzeichenbehafteten kg/Woche gerechnet wird).
            val rohAnpassung = -abweichungKcalProTag
            (Math.round(rohAnpassung / 50.0) * 50).toInt().coerceIn(-MAX_SCHRITT_KCAL, MAX_SCHRITT_KCAL)
        }

        val grenze = minOf(MAX_ANPASSUNG_KCAL, tdee / 5)
        // Liegt die alte Korrektur schon außerhalb (der Verbrauch ist gesunken), darf sie zurück, aber nicht weiter weg.
        val begrenzt = (bisherigeAnpassung + schritt)
            .coerceIn(minOf(-grenze, bisherigeAnpassung), maxOf(grenze, bisherigeAnpassung)) - bisherigeAnpassung
        val empfehlung = begrenzt.takeIf { it != 0 && !zuDuenn && !nichtGehalten }

        return CalibrationResult(
            ausreichendDaten = true,
            tatsaechlicheAenderungKgProWoche = tatsaechlichProWoche.rundeAufZweiNachkommastellen(),
            erwarteteAenderungKgProWoche = erwartetProWoche.rundeAufZweiNachkommastellen(),
            abweichungKgProWoche = abweichungProWoche.rundeAufZweiNachkommastellen(),
            empfohleneKcalAnpassung = empfehlung,
            zuUngenau = schritt == 0 && abs(abweichungProWoche) >= MIN_ABWEICHUNG_KG_PRO_WOCHE &&
                abs(abweichungProWoche) < unsicherheitProWoche,
            zeitraumTage = zeitraumTage,
            tagebuchTage = imZeitraum.size,
            tagebuchSchnitt = schnitt?.roundToInt(),
            tagebuchZuDuenn = schritt != 0 && zuDuenn,
            richtwertNichtGehalten = schritt != 0 && nichtGehalten,
            grenzeErreicht = schritt != 0 && begrenzt == 0,
        )
    }

    private fun Double.rundeAufZweiNachkommastellen(): Double = (this * 100).roundToInt() / 100.0
}
