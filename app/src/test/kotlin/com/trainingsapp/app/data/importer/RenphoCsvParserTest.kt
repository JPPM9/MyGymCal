package com.trainingsapp.app.data.importer

import com.trainingsapp.app.data.importer.renpho.RenphoCsvParser
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RenphoCsvParserTest {

    private val kopf = "\uFEFFDatum,Zeitraum,Gewicht(kg),Körperfett(%),Muskelmasse(kg)\r\n"

    @Test
    fun jeTagZaehltDieSpaetesteMessung() {
        val ergebnis = RenphoCsvParser.parse(
            kopf + "2026.10.01,07:00:00,80.5,18.2,--\r\n2026.10.01,21:00:00,81.0,--,35.1\r\n",
        )
        val eintrag = ergebnis.eintraege.single()
        assertEquals(LocalDate.of(2026, 10, 1), eintrag.datum)
        assertEquals(81.0, eintrag.gewichtKg!!, 0.0)
        assertNull(eintrag.koerperfettProzent)
        assertEquals(35.1, eintrag.muskelmasseKg!!, 0.0)
    }

    @Test
    fun nullNegativesUndUnsinnSindKeineMessung() {
        val ergebnis = RenphoCsvParser.parse(
            kopf + "2026.10.01,07:00:00,0,18,30\r\n2026.10.02,07:00:00,-5,18,30\r\n" +
                "2026.10.03,07:00:00,NaN,18,30\r\n2026.10.04,07:00:00,80,0,--\r\n",
        )
        val eintrag = ergebnis.eintraege.single()
        assertEquals(80.0, eintrag.gewichtKg!!, 0.0)
        assertNull(eintrag.koerperfettProzent)
        assertEquals(3, ergebnis.uebersprungen)
    }

    @Test
    fun fremdeDateiWirdAbgelehnt() {
        val ergebnis = RenphoCsvParser.parse("Name;Wert\nA;1\n")
        assertEquals(emptyList<Any>(), ergebnis.eintraege)
        assertEquals(1, ergebnis.fehlerZeilen.size)
    }
}
