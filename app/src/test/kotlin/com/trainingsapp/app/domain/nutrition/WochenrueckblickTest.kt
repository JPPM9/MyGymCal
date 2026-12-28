package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.Naehrwerte
import com.trainingsapp.app.data.model.TagesSumme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WochenrueckblickTest {
    // Mittwoch, 11.11.2026 (KW 46) → Rückblick auf KW 45: Mo 02.11. bis So 08.11.
    private val mittwoch = LocalDate.of(2026, 11, 11)
    private val ziel = TagesZiel(kcal = 2500, proteinGramm = 160, fettGramm = 80, kohlenhydrateGramm = 280)

    private fun tag(datum: LocalDate, kcal: Double, p: Double, kh: Double = 250.0, f: Double = 80.0, mitLebensmittel: Boolean = true) =
        TagesSumme(datum, Naehrwerte(kcal, p, f, kh), eintraege = 3, mitLebensmittel = mitLebensmittel)

    private fun woche(start: LocalDate, vararg protein: Double) =
        protein.mapIndexed { i, p -> tag(start.plusDays(i.toLong()), 2400.0, p) }

    @Test fun waehltDieAbgeschlosseneWocheUndAmSonntagDieLaufende() {
        assertEquals(LocalDate.of(2026, 11, 2), WochenrueckblickRechner.rueckblickWoche(mittwoch))
        assertEquals(LocalDate.of(2026, 11, 2), WochenrueckblickRechner.rueckblickWoche(LocalDate.of(2026, 11, 8)))
        assertEquals(LocalDate.of(2026, 11, 2), WochenrueckblickRechner.rueckblickWoche(LocalDate.of(2026, 11, 9)))
        assertTrue(WochenrueckblickRechner.zeigeAufStartseite(LocalDate.of(2026, 11, 8)))
        assertTrue(WochenrueckblickRechner.zeigeAufStartseite(LocalDate.of(2026, 11, 9)))
        assertFalse(WochenrueckblickRechner.zeigeAufStartseite(mittwoch))
    }

    @Test fun ohneEintraegeKeinRueckblick() {
        assertNull(WochenrueckblickRechner.berechne(emptyList(), mittwoch, ziel, 80.0))
        // Einträge nur in der laufenden Woche zählen nicht für den Rückblick auf die letzte
        assertNull(WochenrueckblickRechner.berechne(woche(LocalDate.of(2026, 11, 9), 150.0), mittwoch, ziel, 80.0))
    }

    @Test fun makrosGegenRichtwertUndTageImBereich() {
        // Richtwert Protein 160 g, Bereich 144–176 g
        val summen = woche(LocalDate.of(2026, 11, 2), 150.0, 170.0, 120.0, 100.0, 180.0)
        val r = WochenrueckblickRechner.berechne(summen, mittwoch, ziel, 80.0)!!
        assertEquals(45, r.kalenderwoche)
        assertFalse(r.laufend)
        assertEquals(5, r.erfassteTage)
        val protein = r.makros.first { it.name == "Protein" }
        assertEquals(144.0, protein.durchschnittGramm, 0.001)
        assertEquals(2, protein.tageImBereich)
        assertEquals(2, protein.tageUnter)
        assertEquals(5, protein.tageMitWerten)
        assertEquals(1.8, r.proteinJeKg!!, 0.001)
        assertEquals(2500, r.kcalRichtwert)
    }

    @Test fun schnellKalorienTageZaehlenBeiKcalAberNichtBeiMakros() {
        val start = LocalDate.of(2026, 11, 2)
        val summen = listOf(
            tag(start, 2000.0, 140.0),
            tag(start.plusDays(1), 3000.0, 0.0, kh = 0.0, f = 0.0, mitLebensmittel = false),
        )
        val r = WochenrueckblickRechner.berechne(summen, mittwoch, ziel, 70.0)!!
        assertEquals(2500.0, r.kcalDurchschnitt!!, 0.001)
        assertEquals(140.0, r.makros[0].durchschnittGramm, 0.001)
        assertEquals(1, r.makros[0].tageMitWerten)
        assertEquals(2.0, r.proteinJeKg!!, 0.001)
    }

    @Test fun vergleichZurVorwoche() {
        val summen = woche(LocalDate.of(2026, 10, 26), 120.0, 120.0) + woche(LocalDate.of(2026, 11, 2), 150.0, 150.0)
        val r = WochenrueckblickRechner.berechne(summen, mittwoch, ziel, null)!!
        assertEquals(30.0, r.vorwoche!!.protein!!, 0.001)
        assertEquals(0.0, r.vorwoche!!.kcal!!, 0.001)
        assertNull(r.proteinJeKg)
        assertNull(WochenrueckblickRechner.berechne(woche(LocalDate.of(2026, 11, 2), 150.0), mittwoch, ziel, null)!!.vorwoche)
    }

    @Test fun hinweiseSachlichUndHoechstensDrei() {
        // zwei Tage, Protein deutlich unter Richtwert und unter 1,6 g/kg
        val summen = woche(LocalDate.of(2026, 11, 2), 90.0, 100.0)
        val r = WochenrueckblickRechner.berechne(summen, mittwoch, ziel, 80.0)!!
        assertEquals(3, r.hinweise.size)
        assertTrue(r.hinweise[0].startsWith("Nur an 2 Tagen eingetragen"))
        assertTrue(r.hinweise[1].contains("1,2 g Protein je kg") && r.hinweise[1].contains("unter"))
        assertTrue(r.hinweise[2].contains("an 2 von 2 Tagen"))
    }

    @Test fun imProteinBereichKeinUnterHinweis() {
        val summen = woche(LocalDate.of(2026, 11, 2), 160.0, 160.0, 165.0, 155.0)
        val r = WochenrueckblickRechner.berechne(summen, mittwoch, ziel, 85.0)!!
        assertEquals(1, r.hinweise.size)
        assertTrue(r.hinweise[0].contains("im oft genannten Bereich"))
    }

    @Test fun vorzeichenText() {
        assertEquals("+120", WochenrueckblickRechner.vorzeichen(119.6))
        assertEquals("−45", WochenrueckblickRechner.vorzeichen(-45.2))
        assertEquals("±0", WochenrueckblickRechner.vorzeichen(0.3))
    }
}
