package com.trainingsapp.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SatzTypTest {

    private fun satz(kg: Double, wdh: Int, typ: SatzTyp) = SetEntry(
        sessionId = 1,
        exerciseId = 1,
        exerciseName = "Bankdrücken",
        satzNummer = 1,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = Instant.EPOCH,
        satzTyp = typ,
    )

    @Test
    fun `Volumen enthaelt Drop-Saetze, aber keine Aufwaermsaetze`() {
        val saetze = listOf(
            satz(40.0, 10, SatzTyp.AUFWAERMSATZ),
            satz(90.0, 8, SatzTyp.NORMAL),
            satz(70.0, 12, SatzTyp.DROPSATZ),
            satz(95.0, 5, SatzTyp.VERSAGEN),
        )
        assertEquals(90.0 * 8 + 70.0 * 12 + 95.0 * 5, saetze.totalVolume(), 0.0)
    }

    @Test
    fun `nur Normal und Versagen zaehlen fuer Rekorde`() {
        val fuerPr = SatzTyp.entries.filter { it.zaehltFuerPr }
        assertEquals(listOf(SatzTyp.NORMAL, SatzTyp.VERSAGEN), fuerPr)
    }

    @Test
    fun `erneutes Antippen des gewaehlten Typs fuehrt zurueck zu Normal`() {
        assertEquals(SatzTyp.DROPSATZ, SatzTyp.NORMAL.umschaltenAuf(SatzTyp.DROPSATZ))
        assertEquals(SatzTyp.NORMAL, SatzTyp.DROPSATZ.umschaltenAuf(SatzTyp.DROPSATZ))
        assertEquals(SatzTyp.VERSAGEN, SatzTyp.DROPSATZ.umschaltenAuf(SatzTyp.VERSAGEN))
    }

    @Test
    fun `unbekannte gespeicherte Werte fallen auf Normal zurueck`() {
        assertEquals(SatzTyp.NORMAL, SatzTyp.fromStored(null))
        assertEquals(SatzTyp.NORMAL, SatzTyp.fromStored("UNBEKANNT"))
        assertEquals(SatzTyp.AUFWAERMSATZ, SatzTyp.fromStored("AUFWAERMSATZ"))
    }
}
