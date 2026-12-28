package com.trainingsapp.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberFormattingTest {

    @Test
    fun `Gewichte ohne Punkt-Null und mit deutschem Komma`() {
        assertEquals("90", 90.0.formatKg())
        assertEquals("82,5", 82.5.formatKg())
        assertEquals("1,25", 1.25.formatKg())
    }

    @Test
    fun `Rechenreste werden gerundet`() {
        assertEquals("0,3", (0.1 + 0.2).formatKg())
        assertEquals("82,5", 82.49999999.formatKg())
    }

    @Test
    fun `Volumen mit Tausenderpunkt`() {
        assertEquals("12.400", 12400.0.formatVolumen())
        assertEquals("980", 980.4.formatVolumen())
    }

    @Test
    fun `Eingabefelder bleiben bei null leer und lesen Komma wie Punkt`() {
        assertEquals("", (null as Double?).formatOrEmpty())
        assertEquals(82.5, "82,5".parseGermanDouble()!!, 0.0)
        assertEquals(82.5, "82.5".parseGermanDouble()!!, 0.0)
        assertNull("NaN".parseGermanDouble())
        assertNull("Infinity".parseGermanDouble())
        assertNull("-Infinity".parseGermanDouble())
        assertNull("1e9".parseGermanDouble())
        assertNull("1E-2".parseGermanDouble())
    }

    @Test
    fun `Anzahlen werden korrekt gebeugt`() {
        assertEquals("1 Satz", 1.saetzeText())
        assertEquals("0 Sätze", 0.saetzeText())
        assertEquals("1 Training", 1.trainingsText())
        assertEquals("3 Trainings", 3.trainingsText())
        assertEquals("1 Satz wird", 1.saetzeMitVerb("wird", "werden"))
        assertEquals("2 Sätze werden", 2.saetzeMitVerb("wird", "werden"))
    }
}
