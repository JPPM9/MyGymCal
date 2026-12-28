package com.trainingsapp.app.domain.records

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.kurzText
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.history.SatzTrendRechner

/**
 * Gemeinsame Rekord-Regeln für Live-Meldung, Historie, Statistik und Dashboard:
 * - **Höchstgewicht:** schwerer als jeder frühere Arbeitssatz.
 * - **Stärkster Satz:** höheres geschätztes 1RM als jeder frühere Arbeitssatz — dieselbe Rechnung
 *   und Toleranz wie die Trend-Pfeile. Ein leichter Satz mit vielen Wiederholungen (z. B. ein
 *   nicht markierter Aufwärmsatz) wird so nie zum Rekord. Bei reinen Körpergewichtsübungen
 *   (alle Sätze 0 kg) zählen stattdessen die Wiederholungen.
 */
object Rekordregel {

    fun istHoechstgewicht(gewichtKg: Double, frueher: List<SetEntry>): Boolean =
        frueher.isNotEmpty() && gewichtKg > frueher.maxOf { it.gewichtKg }

    fun istStaerksterSatz(gewichtKg: Double, wiederholungen: Int, frueher: List<SetEntry>, dauerSekunden: Int? = null): Boolean {
        if (frueher.isEmpty()) return false
        // Zeitsätze (Plank, Cardio) zählen nach der längsten Dauer — Gewicht × Wiederholungen sagt dort nichts.
        if (dauerSekunden != null) {
            val bisher = frueher.mapNotNull { it.dauerSekunden }.maxOrNull() ?: return false
            return dauerSekunden > bisher
        }
        if (gewichtKg <= 0.0 && frueher.all { it.gewichtKg <= 0.0 }) {
            return wiederholungen > frueher.maxOf { it.wiederholungen }
        }
        val jetzt = SatzTrendRechner.geschaetztes1rm(gewichtKg, wiederholungen)
        val bisher = frueher.maxOf { SatzTrendRechner.geschaetztes1rm(it.gewichtKg, it.wiederholungen) }
        return if (bisher <= 0.0) jetzt > 0.0 else (jetzt - bisher) / bisher > SatzTrendRechner.TOLERANZ
    }

    /** Der stärkste Satz einer Liste nach derselben Regel; bei Gleichstand der frühere. */
    fun staerksterSatz(saetze: List<SetEntry>): SetEntry? {
        if (saetze.isEmpty()) return null
        if (saetze.any { it.istZeitsatz }) {
            return saetze.filter { it.istZeitsatz }.sortedBy { it.timestamp }
                .maxWithOrNull(compareBy({ it.dauerSekunden ?: 0 }, { it.gewichtKg }))
        }
        val nurKoerpergewicht = saetze.all { it.gewichtKg <= 0.0 }
        return saetze.sortedBy { it.timestamp }.maxByOrNull { satz ->
            if (nurKoerpergewicht) satz.wiederholungen.toDouble() else SatzTrendRechner.geschaetztes1rm(satz.gewichtKg, satz.wiederholungen)
        }
    }
}

/** „92,5 kg × 10 (≈ 123 kg 1RM)“, bei Körpergewicht ohne Zusatzlast „15 Wdh.“ */
fun SetEntry.rekordText(): String = if (istZeitsatz) {
    kurzText()
} else if (gewichtKg <= 0.0) {
    tr("$wiederholungen Wdh.", "$wiederholungen reps")
} else {
    val einsRm = SatzTrendRechner.geschaetztes1rm(gewichtKg, wiederholungen)
    "${gewichtKg.formatKg()} kg × $wiederholungen" + if (wiederholungen > 1) " (≈ ${Math.round(einsRm)} kg 1RM)" else ""
}
