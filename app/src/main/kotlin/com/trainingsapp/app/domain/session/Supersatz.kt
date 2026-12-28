package com.trainingsapp.app.domain.session

/** Eine Übung der laufenden Einheit aus Sicht des Supersatzes; [saetze] zählt ohne Aufwärmsätze. */
data class SupersatzUebung(val id: Long, val gruppe: Int?, val aktiv: Boolean, val saetze: Int)

/** Wohin es nach einem Satz geht; [pause] = die Runde ist fertig, erst jetzt wird pausiert. */
data class SupersatzSchritt(val naechsteId: Long, val pause: Boolean)

object Supersatz {

    /**
     * Nach einem Satz von [id] (schon mitgezählt): ohne Pause weiter zur nächsten Übung der Gruppe, die in dieser Runde
     * noch fehlt; fehlt keine, geht es nach der Pause bei der Übung mit den wenigsten Sätzen weiter (bei Gleichstand die erste).
     * Null = kein Supersatz (mehr), dann gilt der normale Ablauf.
     */
    fun nachSatz(uebungen: List<SupersatzUebung>, id: Long): SupersatzSchritt? {
        val index = uebungen.indexOfFirst { it.id == id }
        val gruppe = uebungen.getOrNull(index)?.gruppe ?: return null
        val offen = (uebungen.drop(index + 1) + uebungen.take(index)).filter { it.gruppe == gruppe && it.aktiv }
        if (offen.isEmpty()) return null
        offen.firstOrNull { it.saetze < uebungen[index].saetze }?.let { return SupersatzSchritt(it.id, pause = false) }
        return SupersatzSchritt(uebungen.filter { it.gruppe == gruppe && it.aktiv }.minBy { it.saetze }.id, pause = true)
    }
}
