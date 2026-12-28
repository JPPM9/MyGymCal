package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DuellTest {

    private val heute = LocalDate.of(2026, 10, 1)

    private fun satz(session: Long, tag: LocalDate, kg: Double, wdh: Int, uebung: Long = 1, typ: SatzTyp = SatzTyp.NORMAL, dauer: Int? = null) =
        SetEntry(
            sessionId = session,
            exerciseId = uebung,
            exerciseName = if (uebung == 1L) "Bankdrücken" else "Kniebeuge",
            satzNummer = 1,
            gewichtKg = kg,
            wiederholungen = wdh,
            timestamp = tag.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
            satzTyp = typ,
            dauerSekunden = dauer,
        )

    @Test
    fun `Wochenduell nennt den Abstand neutral`() {
        assertEquals("Du liegst 12 % vor deinem Stand von vor 4 Wochen", WochenDuell(112, 100).text)
        assertEquals("Du liegst 20 % hinter deinem Stand von vor 4 Wochen", WochenDuell(80, 100).text)
        assertEquals("Du bist auf Augenhöhe mit deinem Stand von vor 4 Wochen", WochenDuell(101, 100).text)
    }

    @Test
    fun `ohne Punkte diese Woche nennt das Duell die Zahlen statt minus 100 Prozent`() {
        assertEquals("Diese Woche noch keine Punkte; vor 4 Wochen waren es bis heute 68 XP", WochenDuell(0, 68).text)
    }

    @Test
    fun `ohne Punkte vor 4 Wochen gibt es keine Vergleichsdaten`() {
        val duell = WochenDuell(jetztXp = 120, damalsXp = 0)
        assertEquals("Noch keine Vergleichsdaten", duell.text)
        assertNull(duell.prozent)
    }

    @Test
    fun `Uebung wird gegen die Einheit mindestens 28 Tage davor verglichen`() {
        val sets = listOf(
            satz(1, heute.minusDays(40), 60.0, 10), // 1RM 80
            satz(2, heute.minusDays(30), 70.0, 10), // 1RM ≈ 93, älteste ≥ 28 Tage vor Einheit 3: gewinnt, weil später
            satz(3, heute.minusDays(1), 90.0, 6), // 1RM 108
            satz(4, heute.minusDays(10), 80.0, 5), // liegt zwischen — zählt nicht (weniger als 28 Tage vor Einheit 3? 9 Tage)
        )
        val duell = Duell.uebungen(sets, sessionId = 3).single()
        assertEquals("Bankdrücken", duell.uebung)
        assertEquals(108, duell.jetztKg)
        assertEquals(93, duell.damalsKg)
        assertEquals(16, duell.prozent)
    }

    @Test
    fun `ohne aeltere Einheit gibt es kein Duell`() {
        val sets = listOf(satz(1, heute.minusDays(10), 60.0, 10), satz(2, heute, 70.0, 10))
        assertTrue(Duell.uebungen(sets, 2).isEmpty())
    }

    @Test
    fun `Aufwaermsaetze, Zeitsaetze und Koerpergewicht zaehlen nicht`() {
        val sets = listOf(
            satz(1, heute.minusDays(40), 100.0, 10, typ = SatzTyp.AUFWAERMSATZ),
            satz(1, heute.minusDays(40), 0.0, 15, uebung = 2),
            satz(1, heute.minusDays(40), 20.0, 1, uebung = 2, dauer = 60),
            satz(2, heute, 50.0, 10),
            satz(2, heute, 0.0, 20, uebung = 2),
            satz(2, heute, 20.0, 1, uebung = 2, dauer = 90),
        )
        assertTrue(Duell.uebungen(sets, 2).isEmpty())
    }

    @Test
    fun `nur Uebungen der gewaehlten Einheit erscheinen`() {
        val sets = listOf(
            satz(1, heute.minusDays(40), 60.0, 10),
            satz(1, heute.minusDays(40), 80.0, 10, uebung = 2),
            satz(2, heute, 65.0, 10),
        )
        assertEquals(listOf("Bankdrücken"), Duell.uebungen(sets, 2).map { it.uebung })
    }
}
