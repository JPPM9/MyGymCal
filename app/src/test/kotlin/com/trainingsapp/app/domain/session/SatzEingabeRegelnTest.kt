package com.trainingsapp.app.domain.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SatzEingabeRegelnTest {

    @Test
    fun `gueltige Werte im erlaubten Bereich werden akzeptiert`() {
        val ok = SatzEingabeRegeln.pruefe("82,5", "8", "", "8,5", "2", zeitbasiert = false)
        assertNotNull(ok)
        assertEquals(82.5, ok!!.gewichtKg, 0.0)
        assertEquals(8, ok.wiederholungen)
        assertEquals(8.5, ok.rpe!!, 0.0)
        assertEquals(2, ok.rir)
    }

    @Test
    fun `ueberhoehte oder nicht-endliche Gewichte werden abgelehnt`() {
        assertNull(SatzEingabeRegeln.gewicht("1000,1", zeitbasiert = false))
        assertNull(SatzEingabeRegeln.gewicht("-1", zeitbasiert = false))
        assertNull(SatzEingabeRegeln.gewicht("NaN", zeitbasiert = false))
        assertNull(SatzEingabeRegeln.gewicht("Infinity", zeitbasiert = false))
        assertNull(SatzEingabeRegeln.gewicht("1e9", zeitbasiert = false))
        assertEquals(0.0, SatzEingabeRegeln.gewicht("", zeitbasiert = true)!!, 0.0)
        assertEquals(1000.0, SatzEingabeRegeln.gewicht("1000", zeitbasiert = false)!!, 0.0)
    }

    @Test
    fun `Wiederholungen und RPE pruefen ihre Grenzen`() {
        assertNull(SatzEingabeRegeln.wiederholungen("0"))
        assertNull(SatzEingabeRegeln.wiederholungen("1000"))
        assertEquals(999, SatzEingabeRegeln.wiederholungen("999"))
        assertFalse(SatzEingabeRegeln.rpeGueltig("0.5"))
        assertFalse(SatzEingabeRegeln.rpeGueltig("10.5"))
        assertTrue(SatzEingabeRegeln.rpeGueltig("9,5"))
        assertTrue(SatzEingabeRegeln.rpeGueltig(""))
        assertFalse(SatzEingabeRegeln.rirGueltig("21"))
    }

    @Test
    fun `Stepper rechnet mit Komma und bleibt in den Grenzen`() {
        assertEquals("82,5", SatzEingabeRegeln.gewichtMit("80", 2.5))
        assertEquals("77,5", SatzEingabeRegeln.gewichtMit("80", -2.5))
        assertEquals("0", SatzEingabeRegeln.gewichtMit("1,25", -2.5))
        assertEquals("1000", SatzEingabeRegeln.gewichtMit("999", 5.0))
        assertEquals("2,5", SatzEingabeRegeln.gewichtMit("", 2.5))
        assertEquals("9", SatzEingabeRegeln.wiederholungenMit("8", 1))
        assertEquals("1", SatzEingabeRegeln.wiederholungenMit("1", -1))
        assertEquals("1", SatzEingabeRegeln.wiederholungenMit("", -1))
        assertEquals("999", SatzEingabeRegeln.wiederholungenMit("999", 1))
        assertEquals("35", SatzEingabeRegeln.dauerMit("30", 5))
        assertEquals("1", SatzEingabeRegeln.dauerMit("3", -5))
    }
}
