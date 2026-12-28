package com.trainingsapp.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WochenserieTest {

    private val montag = LocalDate.of(2026, 12, 21)
    private val freitag = montag.plusDays(4)

    /** [anzahl] Trainings in der Woche, die [wochen] Wochen zurückliegt. */
    private fun woche(wochen: Long, anzahl: Int) = List(anzahl) { montag.minusWeeks(wochen).plusDays(it * 2L) }

    @Test
    fun `Ruhetage brechen die Serie nicht`() {
        assertEquals(Wochenserie(3, 3), wochenserie(woche(0, 3) + woche(1, 3) + woche(2, 4), 3, freitag))
    }

    @Test
    fun `laufende Woche zaehlt erst mit erreichtem Ziel, bricht aber nichts`() {
        assertEquals(Wochenserie(2, 2), wochenserie(woche(0, 2) + woche(1, 3) + woche(2, 3), 3, freitag))
    }

    @Test
    fun `verfehlte Woche beendet die Serie, der Rekord bleibt`() {
        assertEquals(Wochenserie(1, 3), wochenserie(woche(1, 3) + woche(2, 2) + woche(3, 3) + woche(4, 3) + woche(5, 3), 3, freitag))
    }

    @Test
    fun `ohne Ziel reicht ein Training, ueber den Jahreswechsel`() {
        val tage = listOf(LocalDate.of(2026, 12, 27), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 4))
        assertEquals(Wochenserie(3, 3), wochenserie(tage, null, LocalDate.of(2027, 1, 5)))
    }

    @Test
    fun `ohne Trainings null`() {
        assertEquals(Wochenserie(0, 0), wochenserie(emptyList(), 3, freitag))
    }
}
