package com.trainingsapp.app.domain.progression

import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.domain.insights.InsightEngine
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Eine leichtere Woche: Trainings in [von, bis) waren bewusst leicht und sind danach keine Vorlage für Vorschläge.
 * shortcut: nur die letzte wird gemerkt, eine Liste erst, wenn ältere Wochen die Vorschläge stören.
 */
data class LeichteWoche(val von: Instant, val bis: Instant, val verschoben: Instant? = null) {
    /** Ab hier zählt das nächste Angebot: nach der Woche oder nach dem letzten „Nicht jetzt“. */
    val angebotAb: Instant get() = maxOf(bis, verschoben ?: bis)

    /** Gemessen am Start des Trainings: Wer in der Woche anfängt, trainiert leicht, auch über ihr Ende hinaus. */
    operator fun contains(start: Instant): Boolean = start >= von && start < bis

    companion object {
        const val DAUER_TAGE = 7L

        /** Bis Mitternacht nach dem siebten Tag, der heutige mitgezählt. */
        fun ab(jetzt: Instant, zone: ZoneId = ZoneId.systemDefault()) =
            LeichteWoche(jetzt, jetzt.atZone(zone).toLocalDate().plusDays(DAUER_TAGE).atStartOfDay(zone).toInstant())

        /** „Nicht jetzt“: Das Angebot zählt neu, die letzte Woche bleibt, wie sie war. Ohne frühere gilt eine leere. */
        fun verschoben(letzte: LeichteWoche?, jetzt: Instant) =
            (letzte ?: LeichteWoche(Instant.EPOCH, Instant.EPOCH)).copy(verschoben = jetzt)
    }
}

/** Stagnation zählt nach einer leichteren Woche neu: Sätze aus Trainings, die nach ihr begonnen haben. */
fun saetzeSeit(woche: LeichteWoche?, sessions: List<WorkoutSession>, sets: List<SetEntry>): List<SetEntry> {
    if (woche == null) return sets
    val danach = sessions.filter { it.startZeit >= woche.bis }.mapTo(HashSet()) { it.id }
    return sets.filter { it.sessionId in danach }
}

object LeichteWocheAngebot {

    const val TRAININGSWOCHEN = 6
    const val STAGNIERENDE_UEBUNGEN = 2
    private const val AKTUELL_TAGE = 42L

    /** Angeboten nach [TRAININGSWOCHEN] Wochen mit Training am Stück, wenn mindestens zwei Übungen stagnieren. */
    fun passt(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        letzte: LeichteWoche?,
        jetzt: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        fun montag(tag: LocalDate) = tag.with(DayOfWeek.MONDAY)
        // Nach einer leichteren Woche zählt alles neu.
        val wochen = sessions.filter { letzte == null || it.startZeit >= letzte.angebotAb }
            .mapTo(HashSet()) { montag(it.startZeit.atZone(zone).toLocalDate()) }
        var woche = montag(jetzt.atZone(zone).toLocalDate())
        // Die laufende Woche darf noch leer sein.
        if (woche !in wochen) woche = woche.minusWeeks(1)
        var amStueck = 0
        while (woche in wochen) {
            amStueck++
            woche = woche.minusWeeks(1)
        }
        if (amStueck < TRAININGSWOCHEN) return false
        val stagnierend = InsightEngine.stagnierende(saetzeSeit(letzte, sessions, sets).filterNot { it.istZeitsatz })
            .count { Duration.between(it.timestamp, jetzt).toDays() <= AKTUELL_TAGE }
        return stagnierend >= STAGNIERENDE_UEBUNGEN
    }
}
