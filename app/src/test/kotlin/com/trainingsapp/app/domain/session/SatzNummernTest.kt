package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class SatzNummernTest {

    private fun satz(nr: Int) = SetEntry(
        sessionId = 1, exerciseId = 1, exerciseName = "Bizeps", satzNummer = nr, gewichtKg = 20.0, wiederholungen = 10,
    )

    @Test
    fun `erster Satz bekommt die Nummer 1`() {
        assertEquals(1, SatzNummern.naechste(emptyList()))
    }

    @Test
    fun `naechste Nummer ist die groesste vorhandene plus eins`() {
        assertEquals(4, SatzNummern.naechste(listOf(satz(1), satz(2), satz(3))))
    }

    @Test
    fun `nach dem Loeschen eines mittleren Satzes entstehen keine doppelten Nummern`() {
        // Sätze 1 und 3 sind übrig: die Anzahl (2) ergäbe „3“ ein zweites Mal.
        assertEquals(4, SatzNummern.naechste(listOf(satz(1), satz(3))))
    }

    @Test
    fun `Aktionstext nennt Nummer und Art`() {
        assertEquals("Satz 2 gelöscht", SatzAktion(1, SatzAktion.Art.GELOESCHT, satz(2)).text)
        assertEquals("Satz 3 dupliziert", SatzAktion(2, SatzAktion.Art.DUPLIZIERT, satz(3)).text)
    }
}
