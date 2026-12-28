package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {

    @Test
    fun `Animationen sind nur bei positiver Dauer-Skala aktiv`() {
        assertFalse(Motion.sindAnimationenAktiv(0f))
        assertTrue(Motion.sindAnimationenAktiv(0.5f))
        assertTrue(Motion.sindAnimationenAktiv(1f))
    }

    @Test
    fun `spec nutzt Snap wenn Animationen deaktiviert sind`() {
        assertTrue(Motion.spec<Float>(aktiv = false) is SnapSpec)
        assertTrue(Motion.spec<Float>(aktiv = true) is TweenSpec)
    }

    @Test
    fun `zerlegeGanzzahl erkennt Ganzzahlen mit Tausenderpunkt, Vorzeichen und Wochenziel`() {
        val einfach = Motion.zerlegeGanzzahl("12")!!
        assertEquals(12, einfach.betrag)
        assertEquals("7", einfach.formatiere(7))

        val tausend = Motion.zerlegeGanzzahl("42.600")!!
        assertEquals(42600, tausend.betrag)
        assertEquals("1.200", tausend.formatiere(1200))
        assertEquals("42.600", tausend.formatiere(42600))

        val vorzeichen = Motion.zerlegeGanzzahl("−1.250")!!
        assertEquals(1250, vorzeichen.betrag)
        assertEquals("−1.250", vorzeichen.formatiere(1250))

        val vonZiel = Motion.zerlegeGanzzahl("2 von 3")!!
        assertEquals(2, vonZiel.betrag)
        assertEquals("0 von 3", vonZiel.formatiere(0))
        assertEquals("2 von 3", vonZiel.formatiere(2))
    }

    @Test
    fun `zerlegeGanzzahl laesst Dezimalzahlen, Dauern und Platzhalter unveraendert`() {
        assertNull(Motion.zerlegeGanzzahl("1,25"))
        assertNull(Motion.zerlegeGanzzahl("2,8"))
        assertNull(Motion.zerlegeGanzzahl("45 min"))
        assertNull(Motion.zerlegeGanzzahl("–"))
    }
}
