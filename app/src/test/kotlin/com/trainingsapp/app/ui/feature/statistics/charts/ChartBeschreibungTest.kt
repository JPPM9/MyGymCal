package com.trainingsapp.app.ui.feature.statistics.charts

import com.trainingsapp.app.domain.statistics.WochenWert
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChartBeschreibungTest {
    @Test fun nenntAnzahlHoechstenUndNeuestenWert() {
        val daten = listOf(
            WochenWert(LocalDate.of(2026, 10, 5), 2000.0),
            WochenWert(LocalDate.of(2026, 10, 12), 2450.5),
            WochenWert(LocalDate.of(2026, 10, 19), 2100.0),
        )
        val text = chartBeschreibung(daten)
        assertTrue(text, text.contains("3 Werten"))
        assertTrue(text, text.contains("Höchster Wert 2450,5"))
        assertTrue(text, text.contains("Neuester Wert 2100"))
    }
}
