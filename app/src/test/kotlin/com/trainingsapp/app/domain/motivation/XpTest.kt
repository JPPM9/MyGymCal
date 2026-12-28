package com.trainingsapp.app.domain.motivation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XpTest {

    @Test
    fun `Einheit zaehlt Pauschale, Arbeitssaetze und Rekorde`() {
        assertEquals(50, Xp.einheit(0, 0))
        assertEquals(50 + 2 * 18 + 25 * 2, Xp.einheit(arbeitssaetze = 18, rekorde = 2))
    }

    @Test
    fun `Aktivitaet gibt 1 XP je 2 Minuten und hoechstens 60 am Tag`() {
        assertEquals(0, Xp.aktivitaet(1))
        assertEquals(15, Xp.aktivitaet(30))
        assertEquals(60, Xp.aktivitaet(120))
        assertEquals(60, Xp.aktivitaet(600))
    }

    @Test
    fun `Levelgrenzen folgen 100 mal n hoch 1,5`() {
        assertEquals(0, Xp.xpFuerLevel(1))
        assertEquals(100, Xp.xpFuerLevel(2))
        assertEquals(283, Xp.xpFuerLevel(3))
        assertEquals(800, Xp.xpFuerLevel(5))
    }

    @Test
    fun `Fortschritt an den Grenzen`() {
        val start = Xp.fortschritt(0)
        assertEquals(1, start.level)
        assertEquals("Einsteiger", start.name)
        assertEquals(100, start.xpBisNaechstes)

        val knapp = Xp.fortschritt(99)
        assertEquals(1, knapp.level)
        assertEquals(1, knapp.xpBisNaechstes)

        val zwei = Xp.fortschritt(100)
        assertEquals(2, zwei.level)
        assertEquals("Aktiv", zwei.name)
        assertEquals(0, zwei.xpImLevel)
        assertEquals(183, zwei.xpBisNaechstes)
    }

    @Test
    fun `Anteil im Level liegt zwischen 0 und 1`() {
        val f = Xp.fortschritt(191) // Level 2: 91 von 183
        assertEquals(91f / 183f, f.anteil, 0.0001f)
        assertTrue(Xp.fortschritt(5_000).anteil in 0f..1f)
    }

    @Test
    fun `mindestens zehn Levelnamen, danach bleibt der letzte`() {
        val namen = (1..11).map { Xp.levelName(it) }
        assertEquals(11, namen.distinct().size)
        assertEquals("Legende", Xp.levelName(11))
        assertEquals("Legende", Xp.levelName(40))
    }

    @Test
    fun `negative XP werden als 0 behandelt`() {
        assertEquals(1, Xp.fortschritt(-5).level)
    }
}
