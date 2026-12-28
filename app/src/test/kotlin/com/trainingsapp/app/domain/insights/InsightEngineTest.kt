package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class InsightEngineTest {

    // Donnerstag
    private val heute = LocalDate.of(2026, 10, 1)

    private fun instant(tageZurueck: Long) = heute.minusDays(tageZurueck).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant()

    private fun session(id: Long, tageZurueck: Long) =
        WorkoutSession(id = id, startZeit = instant(tageZurueck), istAbgeschlossen = true)

    private fun satz(session: Long, tageZurueck: Long, kg: Double, wdh: Int, uebung: Long = 1) = SetEntry(
        sessionId = session,
        exerciseId = uebung,
        exerciseName = if (uebung == 1L) "Bankdrücken" else "Kniebeuge",
        satzNummer = 1,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = instant(tageZurueck),
    )

    private fun arten(insights: List<Insight>) = insights.map { it.art }

    @Test
    fun `ohne Daten keine Empfehlungen`() {
        assertTrue(InsightEngine.berechne(emptyList(), emptyList(), null, heute).isEmpty())
    }

    @Test
    fun `lange Pause wird zuerst genannt`() {
        val insights = InsightEngine.berechne(listOf(session(1, 9)), listOf(satz(1, 9, 80.0, 8)), Wochenziel(3, "aus deinem Profil"), heute)
        assertEquals(InsightArt.PAUSE, insights.first().art)
        assertEquals("Dein letztes Training ist 9 Tage her.", insights.first().text)
    }

    @Test
    fun `drei gleiche beste Saetze sind ein Plateau, Abwechslung nicht`() {
        val gleich = listOf(satz(1, 6, 80.0, 8), satz(2, 4, 80.0, 8), satz(3, 2, 80.0, 8))
        val sessions = listOf(session(1, 6), session(2, 4), session(3, 2))
        assertTrue(InsightArt.PLATEAU in arten(InsightEngine.berechne(sessions, gleich, null, heute)))
        val fortschritt = gleich.dropLast(1) + satz(3, 2, 80.0, 9)
        assertTrue(InsightArt.PLATEAU !in arten(InsightEngine.berechne(sessions, fortschritt, null, heute)))
    }

    @Test
    fun `Wochenziel zaehlt Einheiten seit Montag`() {
        val sessions = listOf(session(1, 3), session(2, 1), session(3, 8))
        val insight = InsightEngine.berechne(sessions, emptyList(), Wochenziel(4, "aus deinem Profil"), heute)
            .first { it.art == InsightArt.WOCHENZIEL }
        assertEquals("2 von 4 Einheiten diese Woche", insight.titel)
        assertEquals(InsightTon.NEUTRAL, insight.ton)
    }

    @Test
    fun `Fortschritt nennt die groesste Steigerung seit vier Wochen`() {
        val sessions = listOf(session(1, 35), session(2, 2))
        val sets = listOf(
            satz(1, 35, 80.0, 8), satz(1, 35, 100.0, 5, uebung = 2),
            satz(2, 2, 82.5, 8), satz(2, 2, 110.0, 5, uebung = 2),
        )
        val insight = InsightEngine.berechne(sessions, sets, null, heute).first { it.art == InsightArt.FORTSCHRITT }
        assertEquals("Kniebeuge: +10 kg", insight.titel)
    }

    @Test
    fun `Volumen vergleicht nur abgeschlossene Wochen`() {
        // Woche davor: 22.–28.09. (letzte Woche), 15.–21.09. (vorletzte)
        val sessions = listOf(session(1, 14), session(2, 7), session(3, 0))
        val sets = listOf(satz(1, 14, 100.0, 10), satz(2, 7, 120.0, 10), satz(3, 0, 10.0, 1))
        val insight = InsightEngine.berechne(sessions, sets, null, heute).first { it.art == InsightArt.VOLUMEN }
        assertTrue(insight.text.startsWith("Letzte Woche +20 %"))
    }
}
