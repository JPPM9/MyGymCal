package com.trainingsapp.app.domain.records

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SessionRecordsTest {

    private fun satz(session: Long, tag: Long, kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL, uebung: Long = 1) = SetEntry(
        sessionId = session,
        exerciseId = uebung,
        exerciseName = if (uebung == 1L) "Bankdrücken" else "Kniebeuge",
        satzNummer = 1,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = Instant.EPOCH.plusSeconds(tag * 86_400),
        satzTyp = typ,
    )

    @Test
    fun `erstes Training einer Uebung ist kein Rekord`() {
        assertTrue(SessionRecords.fuer(1, listOf(satz(1, 0, 80.0, 10))).isEmpty())
    }

    @Test
    fun `hoeheres Gewicht als in frueheren Einheiten ist ein Gewichtsrekord`() {
        val saetze = listOf(satz(1, 0, 80.0, 10), satz(2, 7, 82.5, 8))
        val rekord = SessionRecords.fuer(2, saetze).single()
        assertEquals(82.5, rekord.gewichtKg!!, 0.0)
        // 82,5 × 8 ist rechnerisch schwächer als 80 × 10 — kein „stärkster Satz“.
        assertNull(rekord.staerksterSatz)
    }

    @Test
    fun `mehr Wiederholungen bei weniger Gewicht zaehlen nur, wenn das 1RM steigt`() {
        // 92,5 × 10 (≈ 123) schlägt 95 × 8 (≈ 120) …
        val staerker = SessionRecords.fuer(2, listOf(satz(1, 0, 95.0, 8), satz(2, 7, 92.5, 10))).single()
        assertNull(staerker.gewichtKg)
        assertEquals(92.5, staerker.staerksterSatz!!.gewichtKg, 0.0)
        // … ein leichter Satz mit vielen Wiederholungen (z. B. vergessener Aufwärmsatz) nie.
        assertTrue(SessionRecords.fuer(2, listOf(satz(1, 0, 95.0, 8), satz(2, 7, 40.0, 15))).isEmpty())
    }

    @Test
    fun `bei Koerpergewicht ohne Zusatzlast zaehlen die Wiederholungen`() {
        val rekord = SessionRecords.fuer(2, listOf(satz(1, 0, 0.0, 8), satz(2, 7, 0.0, 10))).single()
        assertEquals(10, rekord.staerksterSatz!!.wiederholungen)
        assertEquals("10 Wdh.", rekord.staerksterSatz!!.rekordText())
    }

    @Test
    fun `spaetere Einheiten zaehlen nicht als Vergleichsbasis`() {
        val saetze = listOf(satz(1, 0, 80.0, 10), satz(2, 7, 82.5, 8), satz(3, 14, 90.0, 8))
        assertEquals(1, SessionRecords.fuer(2, saetze).size)
    }

    @Test
    fun `Drop- und Aufwaermsaetze zaehlen weder als Rekord noch als Basis`() {
        val saetze = listOf(
            satz(1, 0, 80.0, 10),
            satz(1, 0, 100.0, 20, SatzTyp.AUFWAERMSATZ),
            satz(2, 7, 90.0, 5, SatzTyp.DROPSATZ),
            satz(2, 7, 80.0, 10),
        )
        assertTrue(SessionRecords.fuer(2, saetze).isEmpty())
    }

    @Test
    fun `Anzahl je Einheit stimmt mit der Einzelberechnung ueberein`() {
        val saetze = listOf(
            satz(1, 0, 80.0, 10), satz(1, 0, 100.0, 5, uebung = 2),
            satz(2, 7, 82.5, 8), satz(2, 7, 100.0, 6, uebung = 2),
            satz(3, 14, 82.5, 8), satz(3, 14, 90.0, 5, uebung = 2),
        )
        val anzahl = SessionRecords.anzahlJeSession(saetze)
        assertEquals(mapOf(1L to 0, 2L to 2, 3L to 0), anzahl)
        listOf(1L, 2L, 3L).forEach { id -> assertEquals(SessionRecords.fuer(id, saetze).size, anzahl[id]) }
    }
}
