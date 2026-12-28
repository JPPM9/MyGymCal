package com.trainingsapp.app.domain.progression

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.SetEntry
import kotlin.math.floor

/** Vorschlag für das heutige Training einer Übung, abgeleitet aus dem letzten Training. */
data class NaechsterSchritt(
    val gewichtKg: Double,
    val wiederholungen: Int,
    val text: String,
    val begruendung: String,
    /** Bewusst weniger Gewicht: Dann zeigt die Oberfläche die Begründung. */
    val leichter: Boolean = false,
)

/**
 * Doppelte Progression: Erst die Wiederholungen bis zum oberen Ende des Zielbereichs steigern,
 * dann das Gewicht erhöhen und wieder am unteren Ende beginnen. Wer zweimal hintereinander mit demselben Gewicht
 * unter dem Zielbereich bleibt, soll etwas leichter neu aufbauen.
 */
object NextStepAdvisor {

    private val BEREICH = Regex("""^\s*(\d+)\s*(?:[-–—]\s*(\d+))?\s*$""")

    /** „8–12“, „8-12“ oder „10“ → Wiederholungsbereich; sonst null. */
    fun zielbereich(zielWiederholungen: String?): IntRange? {
        val treffer = BEREICH.matchEntire(zielWiederholungen ?: return null) ?: return null
        val von = treffer.groupValues[1].toInt()
        val bis = treffer.groupValues[2].toIntOrNull() ?: von
        return if (von in 1..bis) von..bis else null
    }

    private fun bereichText(bereich: IntRange) =
        if (bereich.first == bereich.last) "${bereich.first}" else "${bereich.first}–${bereich.last}"

    /** Um so viel wird das Gewicht nach zwei verfehlten Trainings gesenkt. */
    private const val ENTLASTUNG = 0.9
    private const val MINDESTENS = 0.8

    fun steigerungKg(kategorie: ExerciseCategory): Double = if (kategorie == ExerciseCategory.MASCHINE) 5.0 else 2.5

    /** Leichtere Woche: 90 % vom letzten normalen Training, gleich viele Wiederholungen. */
    fun leichteWoche(vorherigeSaetze: List<SetEntry>, kategorie: ExerciseCategory): NaechsterSchritt? {
        val arbeitssaetze = vorherigeSaetze.filter { it.satzTyp.zaehltFuerPr }
        if (arbeitssaetze.isEmpty()) return null
        val topGewicht = arbeitssaetze.maxOf { it.gewichtKg }
        val wdh = arbeitssaetze.filter { it.gewichtKg == topGewicht }.minOf { it.wiederholungen }
        val schritt = steigerungKg(kategorie)
        // Bei kleinen Gewichten risse die übliche Stufe zu viel weg (10 kg → 5 kg): dann auf halbe Kilo.
        val grob = floor(topGewicht * ENTLASTUNG / schritt) * schritt
        val gewicht = if (grob >= topGewicht * MINDESTENS) grob else floor(topGewicht * ENTLASTUNG * 2) / 2
        return NaechsterSchritt(
            gewichtKg = gewicht,
            wiederholungen = wdh,
            text = tr("Leichtere Woche: ${gewicht.formatKg()} kg × $wdh", "Lighter week: ${gewicht.formatKg()} kg × $wdh"),
            begruendung = if (gewicht < topGewicht) {
                tr("Leichtere Woche: nicht steigern, etwa 90 % vom letzten normalen Training.", "Lighter week: do not progress, about 90% of your last normal workout.")
            } else {
                tr("Leichtere Woche: nicht steigern.", "Lighter week: do not progress.")
            },
            leichter = true,
        )
    }

    fun vorschlag(
        vorherigeSaetze: List<SetEntry>,
        zielWiederholungen: String?,
        kategorie: ExerciseCategory,
        /** Das Training vor dem letzten. */
        davorSaetze: List<SetEntry> = emptyList(),
    ): NaechsterSchritt? {
        val bereich = zielbereich(zielWiederholungen) ?: return null
        val arbeitssaetze = vorherigeSaetze.filter { it.satzTyp.zaehltFuerPr }
        if (arbeitssaetze.isEmpty()) return null
        val topGewicht = arbeitssaetze.maxOf { it.gewichtKg }
        val topSaetze = arbeitssaetze.filter { it.gewichtKg == topGewicht }
        val wenigsteWdh = topSaetze.minOf { it.wiederholungen }
        val ohneGewicht = kategorie == ExerciseCategory.EIGENGEWICHT || topGewicht <= 0.0

        if (wenigsteWdh >= bereich.last && !ohneGewicht) {
            val neu = topGewicht + steigerungKg(kategorie)
            return NaechsterSchritt(
                gewichtKg = neu,
                wiederholungen = bereich.first,
                text = tr("Heute: ${neu.formatKg()} kg × ${bereich.first} versuchen", "Today: try ${neu.formatKg()} kg × ${bereich.first}"),
                begruendung = tr("Letztes Mal alle Sätze mit ${topGewicht.formatKg()} kg bei ${bereich.last} Wdh. geschafft.", "Last time you did all sets with ${topGewicht.formatKg()} kg at ${bereich.last} reps."),
            )
        }
        val davor = davorSaetze.filter { it.satzTyp.zaehltFuerPr }
        val davorTop = davor.filter { it.gewichtKg == topGewicht && davor.maxOf { s -> s.gewichtKg } == topGewicht }
        val zweimalVerfehlt = wenigsteWdh < bereich.first && (davorTop.minOfOrNull { it.wiederholungen } ?: bereich.first) < bereich.first
        val schritt = steigerungKg(kategorie)
        val leichter = floor(topGewicht * ENTLASTUNG / schritt) * schritt
        if (zweimalVerfehlt && !ohneGewicht && leichter > 0.0) {
            return NaechsterSchritt(
                gewichtKg = leichter,
                wiederholungen = bereich.last,
                text = tr("Heute: ${leichter.formatKg()} kg × ${bereich.last} versuchen", "Today: try ${leichter.formatKg()} kg × ${bereich.last}"),
                begruendung = tr("Zweimal unter ${bereich.first} Wdh. mit ${topGewicht.formatKg()} kg: heute leichter, dann neu aufbauen.", "Twice below ${bereich.first} reps with ${topGewicht.formatKg()} kg: go lighter today, then build up again."),
                leichter = true,
            )
        }
        val ziel = if (ohneGewicht) wenigsteWdh + 1 else (wenigsteWdh + 1).coerceAtMost(bereich.last)
        val gewichtText = if (ohneGewicht) "" else "${topGewicht.formatKg()} kg × "
        return NaechsterSchritt(
            gewichtKg = topGewicht,
            wiederholungen = ziel,
            text = tr("Heute: $gewichtText$ziel Wdh. versuchen", "Today: try $gewichtText$ziel reps"),
            begruendung = if (ohneGewicht) {
                tr("Eine Wiederholung mehr als letztes Mal.", "One more rep than last time.")
            } else {
                tr("Ziel ${bereichText(bereich)} Wdh. — eine mehr als letztes Mal, dann folgt mehr Gewicht.", "Goal ${bereichText(bereich)} reps: one more than last time, then more weight.")
            },
        )
    }
}
