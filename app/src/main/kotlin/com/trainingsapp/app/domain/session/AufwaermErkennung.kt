package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry

/**
 * Erkennt vermutlich nicht markierte Aufwärmsätze, damit sie nicht in Volumen, Rekorde, Trends
 * und Steigerungsvorschläge einfließen. Die App fragt nur nach — markiert wird erst auf Tipp.
 */
object AufwaermErkennung {

    /**
     * Bis 70 % des Arbeitsgewichts gilt ein Satz als verdächtig (Nutzerentscheidung):
     * 40 kg vor 70 kg (57 %) fällt auf, ansteigende Arbeitssätze wie 60 → 70 → 80 kg (75 %) nicht.
     */
    const val SCHWELLE = 0.7

    /** Satz-ID plus Zeitpunkt — eine nach dem Löschen wiederverwendete ID erbt so kein „Nein“. */
    fun schluessel(satz: SetEntry): String = "${satz.id}:${satz.timestamp.toEpochMilli()}"

    /**
     * Normale Sätze am Anfang einer Übung, die deutlich leichter sind als das Arbeitsgewicht —
     * der schwerste Arbeitssatz heute oder im letzten Training. Geprüft wird nur der Anfang: bis
     * zum ersten Satz über der Schwelle oder bis zu einem Satz, den der Nutzer schon als
     * Arbeitssatz bestätigt hat (z. B. an einem bewusst leichten Tag). Sätze ohne Gewicht
     * (Körpergewicht) sind nie verdächtig.
     */
    fun verdaechtige(
        saetzeHeute: List<SetEntry>,
        vorherigeSaetze: List<SetEntry>,
        bestaetigteArbeitssaetze: Set<String>,
    ): List<SetEntry> {
        // Zeitsätze (Plank, Cardio) haben kein „Arbeitsgewicht“, an dem sich ein Aufwärmsatz messen ließe.
        if (saetzeHeute.any { it.istZeitsatz }) return emptyList()
        val arbeitsgewicht = (saetzeHeute + vorherigeSaetze)
            .filter { it.satzTyp.zaehltFuerPr }
            .maxOfOrNull { it.gewichtKg }
            ?.takeIf { it > 0.0 }
            ?: return emptyList()
        val grenze = arbeitsgewicht * SCHWELLE
        return saetzeHeute
            .sortedWith(compareBy({ it.satzNummer }, { it.timestamp }))
            .takeWhile { it.gewichtKg <= grenze && schluessel(it) !in bestaetigteArbeitssaetze }
            .filter { it.satzTyp == SatzTyp.NORMAL && it.gewichtKg > 0.0 }
    }
}
