package com.trainingsapp.app.domain.records

import com.trainingsapp.app.data.model.SetEntry

/** Ein in dieser Einheit aufgestellter Rekord für eine Übung. */
data class SessionRekord(
    val exerciseId: Long,
    val exerciseName: String,
    /** Neues Höchstgewicht, sonst null. */
    val gewichtKg: Double?,
    /** Neuer stärkster Satz (geschätztes 1RM, siehe [Rekordregel]), sonst null. */
    val staerksterSatz: SetEntry?,
)

/**
 * Rekorde einer Einheit nach derselben [Rekordregel] wie die Rekord-Meldung im laufenden
 * Training: Verglichen wird mit allen früheren Arbeitssätzen der Übung. Gibt es noch keine, ist
 * der erste Satz kein „Rekord“ — sonst wäre jede neue Übung automatisch einer.
 */
object SessionRecords {

    fun fuer(sessionId: Long, alleSaetze: List<SetEntry>): List<SessionRekord> {
        val relevant = alleSaetze.filter { it.satzTyp.zaehltFuerPr }
        val inSession = relevant.filter { it.sessionId == sessionId }
        if (inSession.isEmpty()) return emptyList()
        val sessionStart = inSession.minOf { it.timestamp }

        return inSession.groupBy { it.exerciseId }.mapNotNull { (exerciseId, saetze) ->
            val frueher = relevant.filter {
                it.exerciseId == exerciseId && it.sessionId != sessionId && it.timestamp < sessionStart
            }
            rekordFuer(exerciseId, saetze, frueher)
        }.sortedBy { it.exerciseName }
    }

    /**
     * Anzahl der Übungen mit Rekord je Einheit, in einem chronologischen Durchlauf über alle
     * Sätze — für die Historie-Liste, die das für jede Karte braucht.
     */
    fun anzahlJeSession(alleSaetze: List<SetEntry>): Map<Long, Int> {
        val sessions = alleSaetze.filter { it.satzTyp.zaehltFuerPr }
            .groupBy { it.sessionId }
            .entries
            .sortedBy { (_, saetze) -> saetze.minOf { it.timestamp } }
        val frueherJeUebung = mutableMapOf<Long, MutableList<SetEntry>>()
        return sessions.associate { (sessionId, saetze) ->
            val nachUebung = saetze.groupBy { it.exerciseId }
            val anzahl = nachUebung.count { (exerciseId, uebungsSaetze) ->
                rekordFuer(exerciseId, uebungsSaetze, frueherJeUebung[exerciseId].orEmpty()) != null
            }
            nachUebung.forEach { (exerciseId, uebungsSaetze) -> frueherJeUebung.getOrPut(exerciseId) { mutableListOf() } += uebungsSaetze }
            sessionId to anzahl
        }
    }

    private fun rekordFuer(exerciseId: Long, saetze: List<SetEntry>, frueher: List<SetEntry>): SessionRekord? {
        if (frueher.isEmpty()) return null
        val maxGewicht = saetze.maxOf { it.gewichtKg }
        val staerkster = Rekordregel.staerksterSatz(saetze)
        val gewichtsRekord = Rekordregel.istHoechstgewicht(maxGewicht, frueher)
        val staerksterRekord = staerkster != null &&
            Rekordregel.istStaerksterSatz(staerkster.gewichtKg, staerkster.wiederholungen, frueher, staerkster.dauerSekunden)
        if (!gewichtsRekord && !staerksterRekord) return null
        return SessionRekord(
            exerciseId = exerciseId,
            exerciseName = saetze.first().exerciseName,
            gewichtKg = maxGewicht.takeIf { gewichtsRekord },
            staerksterSatz = staerkster.takeIf { staerksterRekord },
        )
    }
}
