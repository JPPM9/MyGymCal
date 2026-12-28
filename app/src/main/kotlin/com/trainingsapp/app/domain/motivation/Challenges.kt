package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.TrainingsZiel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil

/** Was eine Woche (Mo–So) für Herausforderungen zählt. */
data class WochenStand(
    val start: LocalDate,
    val einheiten: Int = 0,
    val volumenKg: Double = 0.0,
    /** Übungen mit neuem Rekord, über alle Einheiten der Woche. */
    val rekorde: Int = 0,
    val aktivMinuten: Int = 0,
    val ausdauerEinheiten: Int = 0,
)

enum class ChallengeArt { PLAN_EINHEITEN, AUSDAUER, VOLUMEN, REKORD, AKTIVITAET }

data class Challenge(val art: ChallengeArt, val titel: String, val stand: String, val anteil: Float, val erledigt: Boolean)

/** Drei Herausforderungen je Woche, deterministisch aus Kalenderwoche, Trainingsziel und Daten gewählt. */
object ChallengeRechner {
    const val ANZAHL = 3
    const val STANDARD_EINHEITEN = 2
    private const val VOLUMEN_FAKTOR = 1.05
    private val AKTIVITAET_ZIELE = listOf(60, 90, 120)

    /** Lauf, Rad, Schwimmen — Fußball selbst zählt wie in der Wochenanalyse nicht als Ausdauereinheit. */
    val AUSDAUER_SPORT = setOf(Sportart.JOGGEN, Sportart.RADFAHREN, Sportart.SCHWIMMEN)

    // Fortlaufende Wochennummer ab Referenz-Montag: vermeidet Sprünge/Wiederholungen am Jahreswechsel (52 vs. 53 KW).
    private val REFERENZ_MONTAG = LocalDate.of(2024, 1, 1)

    internal fun seed(wochenStart: LocalDate): Int =
        abs(ChronoUnit.WEEKS.between(REFERENZ_MONTAG, wochenStart).toInt())

    /** Plan-Einheiten immer, Ausdauer beim Fußball-Ziel; der Rest rotiert mit der Kalenderwoche durch. */
    fun waehle(wochenStart: LocalDate, ziel: TrainingsZiel?, vorwocheHatVolumen: Boolean): List<ChallengeArt> {
        val pflicht = listOfNotNull(
            ChallengeArt.PLAN_EINHEITEN,
            ChallengeArt.AUSDAUER.takeIf { ziel == TrainingsZiel.FUSSBALL_ATHLETIK },
        )
        val frei = listOfNotNull(ChallengeArt.VOLUMEN.takeIf { vorwocheHatVolumen }, ChallengeArt.REKORD, ChallengeArt.AKTIVITAET)
        val versatz = seed(wochenStart) % frei.size
        return (pflicht + frei.drop(versatz) + frei.take(versatz)).take(ANZAHL)
    }

    /** [wochenziel]: Plan-Einheiten pro Woche, falls bekannt (siehe Wochenziel.aus). */
    fun fuer(woche: WochenStand, vorwoche: WochenStand?, wochenziel: Int?, ziel: TrainingsZiel?): List<Challenge> {
        val vorVolumen = vorwoche?.volumenKg ?: 0.0
        return waehle(woche.start, ziel, vorVolumen > 0.0).map { art ->
            when (art) {
                ChallengeArt.PLAN_EINHEITEN -> {
                    val n = wochenziel?.coerceIn(1, 7)
                    val titel = when {
                        n == null -> tr("$STANDARD_EINHEITEN Einheiten trainieren", "Do $STANDARD_EINHEITEN workouts")
                        n == 1 -> tr("Eine Plan-Einheit", "One planned workout")
                        else -> tr("Alle $n Plan-Einheiten", "All $n planned workouts")
                    }
                    zaehlen(art, titel, woche.einheiten, n ?: STANDARD_EINHEITEN)
                }
                ChallengeArt.AUSDAUER -> zaehlen(art, tr("Eine Lauf- oder Ausdauer-Einheit", "One run or endurance workout"), woche.ausdauerEinheiten, 1)
                ChallengeArt.REKORD -> zaehlen(art, tr("Ein neuer Rekord", "One new record"), woche.rekorde, 1)
                ChallengeArt.AKTIVITAET -> {
                    val minuten = AKTIVITAET_ZIELE[seed(woche.start) % AKTIVITAET_ZIELE.size]
                    zaehlen(art, tr("$minuten Aktivitätsminuten", "$minuten activity minutes"), woche.aktivMinuten, minuten, tr(" Min.", " min"))
                }
                ChallengeArt.VOLUMEN -> {
                    val ziel = ceil(vorVolumen * VOLUMEN_FAKTOR)
                    Challenge(
                        art,
                        tr("Volumen +5 % gegenüber der Vorwoche", "Volume +5 % compared to the previous week"),
                        tr("${woche.volumenKg.formatVolumen()} von ${ziel.formatVolumen()} kg", "${woche.volumenKg.formatVolumen()} of ${ziel.formatVolumen()} kg"),
                        (woche.volumenKg / ziel).toFloat().coerceIn(0f, 1f),
                        woche.volumenKg >= ziel,
                    )
                }
            }
        }
    }

    private fun zaehlen(art: ChallengeArt, titel: String, ist: Int, ziel: Int, einheit: String = "") = Challenge(
        art, titel, tr("$ist von $ziel$einheit", "$ist of $ziel$einheit"), (ist.toFloat() / ziel).coerceIn(0f, 1f), ist >= ziel,
    )
}
