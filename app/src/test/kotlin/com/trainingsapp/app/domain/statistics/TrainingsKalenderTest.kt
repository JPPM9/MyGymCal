package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class TrainingsKalenderTest {

    private val zone = ZoneId.of("UTC")

    // Sonntag, 18.10.2026 — die aktuelle Woche geht von Mo 12.10. bis So 18.10.
    private val heute = LocalDate.of(2026, 10, 18)

    private fun satz(datum: LocalDate, typ: SatzTyp = SatzTyp.NORMAL) = SetEntry(
        sessionId = 1, exerciseId = 1, exerciseName = "x", satzNummer = 1, gewichtKg = 50.0, wiederholungen = 8,
        timestamp = datum.atTime(10, 0).atZone(zone).toInstant(), satzTyp = typ,
    )

    private fun berechne(sets: List<SetEntry>, tag: LocalDate = heute) = TrainingsKalenderRechner.berechne(sets, tag, zone = zone)

    @Test
    fun `zwoelf Wochen mit je sieben Tagen, Montag bis Sonntag`() {
        val kalender = berechne(emptyList())
        assertEquals(12, kalender.wochen.size)
        assertTrue(kalender.wochen.all { it.size == 7 })
        assertTrue(kalender.wochen.all { it.first().datum.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(LocalDate.of(2026, 10, 12), kalender.wochen.last().first().datum)
        assertEquals(LocalDate.of(2026, 7, 27), kalender.wochen.first().first().datum)
    }

    @Test
    fun `Tage nach heute sind Zukunft und bleiben leer`() {
        val mittwoch = LocalDate.of(2026, 10, 14)
        val kalender = berechne(listOf(satz(LocalDate.of(2026, 10, 13)), satz(LocalDate.of(2026, 10, 16))), mittwoch)
        val aktuelleWoche = kalender.wochen.last()
        assertEquals(listOf(false, false, false, true, true, true, true), aktuelleWoche.map { it.inZukunft })
        assertEquals(0, aktuelleWoche[4].saetze)
        assertEquals(1, kalender.trainingstage)
        assertEquals(11 * 7 + 3, kalender.tageBisHeute)
    }

    @Test
    fun `Intensitaet ist relativ zum fleissigsten Tag in vier Stufen`() {
        val tag1 = LocalDate.of(2026, 10, 12)
        val tag2 = LocalDate.of(2026, 10, 13)
        val tag3 = LocalDate.of(2026, 10, 14)
        val tag4 = LocalDate.of(2026, 10, 15)
        val sets = List(8) { satz(tag4) } + List(4) { satz(tag3) } + List(2) { satz(tag2) } + satz(tag1)
        val woche = berechne(sets).wochen.last()
        assertEquals(8, berechne(sets).maxSaetzeProTag)
        assertEquals(listOf(1, 1, 2, 4, 0, 0, 0), woche.map { it.stufe })
    }

    @Test
    fun `Aufwaermsaetze und fremde Zeitraeume zaehlen nicht`() {
        val tag = LocalDate.of(2026, 10, 12)
        val sets = listOf(satz(tag, SatzTyp.AUFWAERMSATZ), satz(LocalDate.of(2026, 1, 5)))
        val kalender = berechne(sets)
        assertEquals(0, kalender.trainingstage)
        assertEquals(0, kalender.maxSaetzeProTag)
        assertTrue(kalender.wochen.flatten().all { it.stufe == 0 })
    }

    @Test
    fun `Trainingstage zaehlen Tage statt Saetze`() {
        val sets = List(5) { satz(LocalDate.of(2026, 10, 12)) } + satz(LocalDate.of(2026, 10, 15)) + satz(LocalDate.of(2026, 8, 3))
        val kalender = berechne(sets)
        assertEquals(3, kalender.trainingstage)
        assertEquals(12 * 7, kalender.tageBisHeute)
        assertFalse(kalender.wochen.last().last().inZukunft)
    }

    @Test
    fun `eine Aktivitaet macht den Tag zum Trainingstag, auch ohne Saetze`() {
        val joggen = Aktivitaet(datum = LocalDate.of(2026, 10, 16), sportart = Sportart.JOGGEN, minuten = 30)
        val kalender = TrainingsKalenderRechner.berechne(listOf(satz(LocalDate.of(2026, 10, 13))), heute, zone = zone, aktivitaeten = listOf(joggen))

        val tag = kalender.wochen.last().first { it.datum == joggen.datum }
        assertEquals(0, tag.saetze)
        assertEquals(1, tag.aktivitaeten)
        assertTrue(tag.stufe > 0)
        assertEquals(2, kalender.trainingstage)
    }
}
