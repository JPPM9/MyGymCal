package com.trainingsapp.app.domain.session

import com.trainingsapp.app.core.common.formatSekunden
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.data.model.kurzText
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.domain.history.SatzTrendRechner
import com.trainingsapp.app.domain.history.TrendRichtung
import com.trainingsapp.app.domain.insights.InsightArt
import com.trainingsapp.app.domain.insights.InsightEngine
import com.trainingsapp.app.domain.progression.UebungsFortschrittRechner
import com.trainingsapp.app.domain.records.Rekordregel
import com.trainingsapp.app.domain.records.SessionRecords
import com.trainingsapp.app.domain.records.rekordText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ZeitsatzTest {

    private fun zeit(session: Long, tag: Long, sekunden: Int, zusatzKg: Double = 0.0) = SetEntry(
        sessionId = session, exerciseId = 7, exerciseName = "Plank", satzNummer = 1, gewichtKg = zusatzKg, wiederholungen = 0,
        timestamp = Instant.EPOCH.plusSeconds(tag * 86_400), dauerSekunden = sekunden,
    )

    private fun gewicht(session: Long, tag: Long, kg: Double, wdh: Int) = SetEntry(
        sessionId = session, exerciseId = 1, exerciseName = "Bank", satzNummer = 1, gewichtKg = kg, wiederholungen = wdh,
        timestamp = Instant.EPOCH.plusSeconds(tag * 86_400),
    )

    @Test
    fun `Sekunden als kurze Zeit`() {
        assertEquals("45 s", 45.formatSekunden())
        assertEquals("1:05 min", 65.formatSekunden())
        assertEquals("2:00 min", 120.formatSekunden())
    }

    @Test
    fun `Zeitsatz wird an der Dauer erkannt, Kurztext zeigt Zeit und Zusatzgewicht`() {
        assertTrue(zeit(1, 0, 45).istZeitsatz)
        assertFalse(gewicht(1, 0, 50.0, 8).istZeitsatz)
        assertEquals("45 s", zeit(1, 0, 45).kurzText())
        assertEquals("+10 kg · 1:30 min", zeit(1, 0, 90, 10.0).kurzText())
        assertEquals("50 × 8", gewicht(1, 0, 50.0, 8).kurzText())
    }

    @Test
    fun `Zeitsaetze haben kein Volumen`() {
        assertEquals(0.0, listOf(zeit(1, 0, 60), zeit(1, 0, 45, 10.0)).totalVolume(), 0.0)
    }

    @Test
    fun `laengere Haltezeit ist ein Rekord, kuerzere nicht, die erste nie`() {
        val ersteEinheit = SessionRecords.fuer(1, listOf(zeit(1, 0, 45)))
        assertTrue(ersteEinheit.isEmpty())

        val besser = SessionRecords.fuer(2, listOf(zeit(1, 0, 45), zeit(2, 7, 60))).single()
        assertEquals(60, besser.staerksterSatz!!.dauerSekunden)
        assertEquals("1:00 min", besser.staerksterSatz!!.rekordText())

        assertTrue(SessionRecords.fuer(2, listOf(zeit(1, 0, 60), zeit(2, 7, 50))).isEmpty())
    }

    @Test
    fun `Live-Rekord bei Zeitsaetzen vergleicht nur die Dauer`() {
        val frueher = listOf(zeit(1, 0, 45))
        assertTrue(Rekordregel.istStaerksterSatz(0.0, 0, frueher, dauerSekunden = 50))
        assertFalse(Rekordregel.istStaerksterSatz(0.0, 0, frueher, dauerSekunden = 45))
        assertFalse(Rekordregel.istStaerksterSatz(0.0, 0, emptyList(), dauerSekunden = 90))
    }

    @Test
    fun `Trend bei Zeitsaetzen nach Dauer mit Zusatzgewicht als Tiebreak`() {
        val vorher = zeit(1, 0, 40)
        val laenger = SatzTrendRechner.vergleiche(zeit(2, 7, 50), vorher)
        assertEquals(TrendRichtung.HOCH, laenger.richtung)
        assertEquals("+10 s", laenger.text)

        assertEquals(TrendRichtung.RUNTER, SatzTrendRechner.vergleiche(zeit(2, 7, 30), vorher).richtung)
        assertEquals(TrendRichtung.GLEICH, SatzTrendRechner.vergleiche(zeit(2, 7, 40), vorher).richtung)
        assertEquals(TrendRichtung.HOCH, SatzTrendRechner.vergleiche(zeit(2, 7, 40, 5.0), vorher).richtung)
    }

    @Test
    fun `Fortschritt je Uebung nimmt bei Zeitsaetzen die laengste Dauer`() {
        val sets = listOf(zeit(1, 0, 40), zeit(1, 0, 55), zeit(2, 7, 50))
        val f = UebungsFortschrittRechner.berechne(sets, exerciseId = 7, heute = LocalDate.of(1970, 1, 20))
        assertEquals(listOf(55.0, 50.0), f.verlauf.map { it.diagrammWert })
        assertEquals(55, f.bestwert!!.dauerSekunden)
        assertNull(gewicht(1, 0, 50.0, 8).dauerSekunden)
    }

    @Test
    fun `gleiche Haltezeit in drei Einheiten ist kein Plateau-Hinweis`() {
        val sessions = (1L..3L).map { WorkoutSession(id = it, startZeit = Instant.EPOCH.plusSeconds(it * 86_400), istAbgeschlossen = true) }
        val sets = (1L..3L).map { zeit(it, it, 45) }
        val insights = InsightEngine.berechne(sessions, sets, wochenziel = null, heute = LocalDate.of(1970, 1, 10))
        assertTrue(insights.none { it.art == InsightArt.PLATEAU || it.art == InsightArt.FORTSCHRITT })
    }

    @Test
    fun `Aufwaerm-Erkennung ignoriert Zeitsaetze`() {
        val heute = listOf(zeit(2, 7, 20, 5.0), zeit(2, 7, 45, 20.0))
        assertTrue(AufwaermErkennung.verdaechtige(heute, emptyList(), emptySet()).isEmpty())
        assertEquals(SatzTyp.NORMAL, heute.first().satzTyp)
    }
}
