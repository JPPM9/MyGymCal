package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.formatSekunden
import com.trainingsapp.app.core.common.formatKg
import java.time.Instant

data class WorkoutSession(
    val id: Long = 0,
    val planId: Long? = null,
    val planName: String? = null,
    val startZeit: Instant,
    val endZeit: Instant? = null,
    val dauerSekunden: Int? = null,
    val notizen: String? = null,
    val istAbgeschlossen: Boolean = false,
)

data class SetEntry(
    val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val satzNummer: Int,
    val gewichtKg: Double,
    val wiederholungen: Int,
    val rpe: Double? = null,
    val rir: Int? = null,
    val supersatzGruppe: Int? = null,
    val timestamp: Instant = Instant.now(),
    val dauerSekunden: Int? = null,
    val satzTyp: SatzTyp = SatzTyp.NORMAL,
)

/** Haltezeit oder Cardio: Der Satz zählt Sekunden statt Wiederholungen (gewichtKg ist dann Zusatzgewicht). */
val SetEntry.istZeitsatz: Boolean get() = dauerSekunden != null

/** „90 × 8“ bzw. bei Zeitsätzen „45 s“ oder „+10 kg · 45 s“ — für „Letztes Mal“ und Schnell-Buttons. */
fun SetEntry.kurzText(): String = if (istZeitsatz) {
    val zeit = (dauerSekunden ?: 0).formatSekunden()
    if (gewichtKg > 0.0) "+${gewichtKg.formatKg()} kg · $zeit" else zeit
} else {
    "${gewichtKg.formatKg()} × $wiederholungen"
}

/** Ein begonnenes, nie beendetes Training (z. B. per Zurück verlassen oder App beendet). */
data class OffeneSession(
    val session: WorkoutSession,
    val anzahlSaetze: Int,
    /** Zeitpunkt des letzten Satzes, ohne Sätze der Start. Basis für "Speichern" alter Sessions. */
    val letzteAktivitaet: Instant,
)

data class WorkoutSessionDetail(
    val session: WorkoutSession,
    val sets: List<SetEntry>,
)

/** Gesamtvolumen (Gewicht × Wiederholungen), Aufwärmsätze ausgeschlossen. Wird von
 * Historie/Dashboard (Phase 1) sowie Statistiken/PRs (Phase 2) gemeinsam genutzt. */
fun List<SetEntry>.totalVolume(): Double =
    filter { it.satzTyp.zaehltFuerVolumen }.sumOf { it.gewichtKg * it.wiederholungen }
