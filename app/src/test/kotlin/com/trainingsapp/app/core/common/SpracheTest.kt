package com.trainingsapp.app.core.common

import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.Mengen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpracheTest {

    // Vor dem Umschalten geladen: Enum-Werte behalten die Sprache, in der sie zuerst benutzt wurden.
    private val uebungen = SeedData.exercises

    @After fun zuruecksetzen() {
        Sprache.aktuell = Sprache.DEUTSCH
    }

    @Test fun `Zahlen und Texte folgen der Sprache`() {
        assertEquals("82,5", 82.5.formatKg())
        assertEquals("12.400", 12400.formatTausend())
        assertEquals("3 Sätze", 3.saetzeText())
        Sprache.aktuell = Sprache.ENGLISCH
        assertEquals("82.5", 82.5.formatKg())
        assertEquals("12,400", 12400.formatTausend())
        assertEquals("3 sets", 3.saetzeText())
        assertEquals("1 set", 1.saetzeText())
        assertEquals(82.5, 82.5.formatKg().parseGermanDouble()!!, 0.0)
    }

    @Test fun `eigene Namen bleiben unveraendert`() {
        Sprache.aktuell = Sprache.ENGLISCH
        assertEquals("Bench press (barbell)", standardText("Bankdrücken (Langhantel)"))
        assertEquals("Mein Spezialzug", standardText("Mein Spezialzug"))
    }

    @Test fun `jede Standard-Uebung hat genau einen englischen Namen`() {
        Sprache.aktuell = Sprache.ENGLISCH
        val namen = uebungen.map { standardText(it.name) }
        assertEquals(namen.size, namen.toSet().size)
        val deutsch = uebungen.flatMap { listOfNotNull(it.name, it.untergruppe) }
            .filter { it !in ENGLISCH && it.any { c -> c in "äöüß" } }
        assertTrue("$deutsch", deutsch.isEmpty())
    }

    @Test fun `gespeicherte Namen bleiben deutsch und werden nur angezeigt uebersetzt`() {
        Sprache.aktuell = Sprache.ENGLISCH
        assertEquals("Full body A", planText("Ganzkörper A"))
        assertEquals("Full body A 2 (copy)", planText("Ganzkörper A 2 (Kopie)"))
        assertEquals("Suggestion: Football conditioning", planText("Vorschlag: Fußball-Athletik"))
        assertEquals("Mein Plan", planText("Mein Plan"))
        assertEquals("Quick calories", standardText("Schnell-Kalorien"))
        assertEquals("2 pieces · 110 g", Mengen.text(2.0, "Stück", 110.0))
        assertEquals("1 piece · 55 g", Mengen.text(1.0, "Stück", 55.0))
        assertEquals("2 slices · 50 g", Mengen.text(2.0, "Scheibe", 50.0))
    }
}
