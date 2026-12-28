package com.trainingsapp.app.domain.history

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SatzTrendRechnerTest {

    private var naechsteId = 1L

    private fun satz(nr: Int, kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL) = SetEntry(
        id = naechsteId++,
        sessionId = 1,
        exerciseId = 1,
        exerciseName = "Bankdrücken",
        satzNummer = nr,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = Instant.EPOCH.plusSeconds(nr.toLong()),
        satzTyp = typ,
    )

    @Test
    fun `mehr Gewicht bei gleichen Wiederholungen ist ein Fortschritt`() {
        val trend = SatzTrendRechner.vergleiche(satz(1, 82.5, 10), satz(1, 80.0, 10))
        assertEquals(TrendRichtung.HOCH, trend.richtung)
        assertEquals("+2,5 kg", trend.text)
    }

    @Test
    fun `gleiche Werte sind gleich`() {
        val trend = SatzTrendRechner.vergleiche(satz(1, 80.0, 9), satz(1, 80.0, 9))
        assertEquals(TrendRichtung.GLEICH, trend.richtung)
        assertEquals("wie zuletzt", trend.text)
    }

    @Test
    fun `eine Wiederholung weniger ist ein Rueckgang`() {
        val trend = SatzTrendRechner.vergleiche(satz(1, 77.5, 7), satz(1, 77.5, 8))
        assertEquals(TrendRichtung.RUNTER, trend.richtung)
        assertEquals("−1 Wdh.", trend.text)
    }

    @Test
    fun `schwerer mit weniger Wiederholungen ist kein Rueckgang`() {
        // 82,5 × 8 ≈ 104,5 kg 1RM, 80 × 10 ≈ 106,7 kg 1RM
        val trend = SatzTrendRechner.vergleiche(satz(1, 82.5, 8), satz(1, 80.0, 10))
        assertEquals(TrendRichtung.GLEICH, trend.richtung)
        assertEquals("+2,5 kg · −2 Wdh.", trend.text)
    }

    @Test
    fun `schwerer mit einer Wiederholung weniger zaehlt als Fortschritt`() {
        // 85 × 9 = 110,5 kg 1RM, 80 × 10 ≈ 106,7 kg 1RM
        val trend = SatzTrendRechner.vergleiche(satz(1, 85.0, 9), satz(1, 80.0, 10))
        assertEquals(TrendRichtung.HOCH, trend.richtung)
    }

    @Test
    fun `Aufwaermsaetze werden uebersprungen und Arbeitssaetze der Reihe nach verglichen`() {
        val vorher = listOf(satz(1, 40.0, 10, SatzTyp.AUFWAERMSATZ), satz(2, 80.0, 10), satz(3, 80.0, 9))
        val aufwaermen = satz(1, 40.0, 10, SatzTyp.AUFWAERMSATZ)
        val erster = satz(2, 82.5, 10)
        val zweiter = satz(3, 80.0, 9)
        val trends = SatzTrendRechner.trends(listOf(aufwaermen, erster, zweiter), vorher)
        assertNull(trends[aufwaermen.id])
        assertEquals(TrendRichtung.HOCH, trends[erster.id]?.richtung)
        assertEquals(TrendRichtung.GLEICH, trends[zweiter.id]?.richtung)
    }

    @Test
    fun `zusaetzlicher Satz und Drop-Satz bekommen keinen Pfeil`() {
        val vorher = listOf(satz(1, 80.0, 10))
        val eins = satz(1, 80.0, 10)
        val zwei = satz(2, 80.0, 8)
        val drop = satz(3, 60.0, 12, SatzTyp.DROPSATZ)
        val trends = SatzTrendRechner.trends(listOf(eins, zwei, drop), vorher)
        assertTrue(eins.id in trends)
        assertNull(trends[zwei.id])
        assertNull(trends[drop.id])
    }

    @Test
    fun `ohne vorheriges Training gibt es keine Trends`() {
        assertTrue(SatzTrendRechner.trends(listOf(satz(1, 80.0, 10)), emptyList()).isEmpty())
    }
}
