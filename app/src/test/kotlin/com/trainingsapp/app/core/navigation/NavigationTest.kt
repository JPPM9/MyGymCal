package com.trainingsapp.app.core.navigation

import com.trainingsapp.app.ui.feature.fortschritt.FortschrittAnsicht
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {

    @Test
    fun `untere Leiste zeigt vier Reiter mit Fortschritt statt Historie`() {
        assertEquals(
            listOf("Start", "Pläne", "Fortschritt", "Kalorien"),
            TopLevelDestination.entries.map { it.label },
        )
        assertEquals(AppRoute.Fortschritt(), TopLevelDestination.FORTSCHRITT.route)
    }

    @Test
    fun `FortschrittAnsicht loest Startansicht auf und faellt auf Verlauf zurueck`() {
        assertEquals(FortschrittAnsicht.VERLAUF, FortschrittAnsicht.ausName(null))
        assertEquals(FortschrittAnsicht.VERLAUF, FortschrittAnsicht.ausName("UNBEKANNT"))
        assertEquals(FortschrittAnsicht.STATISTIK, FortschrittAnsicht.ausName("STATISTIK"))
        assertEquals(FortschrittAnsicht.LIGA, FortschrittAnsicht.ausName("LIGA"))
    }
}
