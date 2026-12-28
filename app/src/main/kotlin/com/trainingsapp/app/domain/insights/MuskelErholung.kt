package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SetEntry
import java.time.Duration
import java.time.Instant

/** Ampel je Muskelgruppe — nur aus der Zeit seit dem letzten Satz, keine Bewertung des Volumens. */
enum class ErholungsStatus { BELASTET, ERHOLT, LANGE_NICHT, NOCH_NIE }

data class MuskelStatus(
    val gruppe: MuscleGroup,
    /** Zählende Sätze in den letzten 7 Tagen. */
    val saetzeLetzte7Tage: Int,
    /** Zählende Sätze in den 7 Tagen davor, zum Vergleich. */
    val saetzeVorwoche: Int,
    val letzterSatz: Instant?,
    val status: ErholungsStatus,
)

/**
 * Welche Muskelgruppen sind noch belastet, erholt oder länger nicht dran? Rein regelbasiert aus den
 * eigenen Sätzen. Die 48 Stunden sind eine verbreitete Faustregel, keine individuelle Aussage —
 * die Oberfläche kennzeichnet sie als Richtwert. Es gibt bewusst keine Soll-Satzzahlen.
 */
object MuskelErholung {

    const val BELASTET_BIS_STUNDEN = 48L
    const val LANGE_NICHT_AB_TAGEN = 7L

    /** „Ganzkörper“ ist keine einzelne Muskelgruppe — die Sätze solcher Übungen lassen sich nicht zuordnen. */
    val GRUPPEN: List<MuscleGroup> = MuscleGroup.entries - MuscleGroup.GANZKOERPER

    fun berechne(
        sets: List<SetEntry>,
        uebungen: Map<Long, Exercise>,
        jetzt: Instant = Instant.now(),
    ): List<MuskelStatus> {
        val wochenGrenze = jetzt.minus(Duration.ofDays(7))
        val vorwochenGrenze = jetzt.minus(Duration.ofDays(14))
        // Aufwärmsätze zählen nicht: Sie belasten den Muskel kaum und würden „belastet“ vortäuschen.
        val gezaehlt = sets.filter { it.satzTyp.zaehltFuerVolumen && !it.timestamp.isAfter(jetzt) }
            .mapNotNull { satz -> uebungen[satz.exerciseId]?.muskelgruppe?.let { it to satz.timestamp } }
            .groupBy({ it.first }, { it.second })

        return GRUPPEN.map { gruppe ->
            val zeitpunkte = gezaehlt[gruppe].orEmpty()
            val letzter = zeitpunkte.maxOrNull()
            MuskelStatus(
                gruppe = gruppe,
                saetzeLetzte7Tage = zeitpunkte.count { it.isAfter(wochenGrenze) },
                saetzeVorwoche = zeitpunkte.count { it.isAfter(vorwochenGrenze) && !it.isAfter(wochenGrenze) },
                letzterSatz = letzter,
                status = statusFuer(letzter, jetzt),
            )
        }
    }

    private fun statusFuer(letzter: Instant?, jetzt: Instant): ErholungsStatus {
        if (letzter == null) return ErholungsStatus.NOCH_NIE
        val seit = Duration.between(letzter, jetzt)
        return when {
            seit < Duration.ofHours(BELASTET_BIS_STUNDEN) -> ErholungsStatus.BELASTET
            seit < Duration.ofDays(LANGE_NICHT_AB_TAGEN) -> ErholungsStatus.ERHOLT
            else -> ErholungsStatus.LANGE_NICHT
        }
    }
}
