package com.trainingsapp.app.domain.progression

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class LeichteWocheTest {
    // Mittwoch, 2026-12-16
    private val jetzt = Instant.parse("2026-12-16T12:00:00Z")
    private fun vor(tage: Long) = jetzt.minusSeconds(tage * 86_400)

    /** Je Woche eine Einheit, die jüngste vor zwei Tagen. */
    private fun sessions(wochen: Int) = (0 until wochen).map { WorkoutSession(id = it + 1L, startZeit = vor(2 + it * 7L), istAbgeschlossen = true) }

    private fun saetze(sessions: List<WorkoutSession>, vararg uebungen: Long) = sessions.flatMap { s ->
        uebungen.map { SetEntry(sessionId = s.id, exerciseId = it, exerciseName = "Ü$it", satzNummer = 1, gewichtKg = 80.0, wiederholungen = 8, timestamp = s.startZeit) }
    }

    private fun passt(sessions: List<WorkoutSession>, sets: List<SetEntry>, letzte: LeichteWoche? = null) =
        LeichteWocheAngebot.passt(sessions, sets, letzte, jetzt, ZoneOffset.UTC)

    @Test fun `angeboten nach sechs Wochen am Stueck mit zwei stagnierenden Uebungen`() {
        val s = sessions(6)
        assertTrue(passt(s, saetze(s, 1, 2)))
        assertFalse(passt(s, saetze(s, 1)))
        assertFalse(passt(sessions(5), saetze(sessions(5), 1, 2)))
    }

    @Test fun `eine Luecke oder eine juengst beendete leichtere Woche beginnt die Zaehlung neu`() {
        val luecke = sessions(7).filterNot { it.id == 3L }
        assertFalse(passt(luecke, saetze(luecke, 1, 2)))
        val s = sessions(8)
        assertFalse(passt(s, saetze(s, 1, 2), LeichteWoche(vor(30), vor(23))))
    }

    @Test fun `nach der leichteren Woche zaehlt die Stagnation neu`() {
        val s = sessions(8)
        val sets = saetze(s, 1)
        assertEquals(sets, saetzeSeit(null, s, sets))
        // Nur die Trainings nach dem Ende vor 10 Tagen: die vom vorgestrigen und vorletzter Woche.
        assertEquals(listOf(1L, 2L), saetzeSeit(LeichteWoche(vor(17), vor(10)), s, sets).map { it.sessionId })
    }

    @Test fun `Nicht jetzt stellt nur das Angebot zurueck`() {
        val s = sessions(8)
        val sets = saetze(s, 1, 2)
        val verschoben = LeichteWoche.verschoben(null, vor(10))
        assertFalse(passt(s, sets, verschoben))
        assertEquals(sets, saetzeSeit(verschoben, s, sets))
        assertFalse(vor(10) in verschoben)
        // Nach einer echten Woche bleibt deren Ende für die Stagnation gültig.
        val echte = LeichteWoche(vor(30), vor(20))
        assertEquals(saetzeSeit(echte, s, sets), saetzeSeit(LeichteWoche.verschoben(echte, vor(1)), s, sets))
    }

    @Test fun `die Woche reicht bis Mitternacht nach dem siebten Tag`() {
        val w = LeichteWoche.ab(jetzt, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-12-23T00:00:00Z"), w.bis)
        assertTrue(jetzt in w)
        assertFalse(w.bis in w)
    }

    @Test fun `Vorschlag sind neunzig Prozent mit gleich vielen Wiederholungen`() {
        val vorher = saetze(sessions(1), 1)
        val schritt = NextStepAdvisor.leichteWoche(vorher, ExerciseCategory.FREIHANTEL)!!
        assertEquals(70.0, schritt.gewichtKg, 0.0)
        assertEquals(8, schritt.wiederholungen)
        assertTrue(schritt.leichter)
        assertNull(NextStepAdvisor.leichteWoche(emptyList(), ExerciseCategory.FREIHANTEL))
        // Kleine Gewichte: die übliche Stufe risse zu viel weg.
        fun leicht(kg: Double, kategorie: ExerciseCategory) = NextStepAdvisor.leichteWoche(vorher.map { it.copy(gewichtKg = kg) }, kategorie)!!.gewichtKg
        assertEquals(9.0, leicht(10.0, ExerciseCategory.MASCHINE), 0.0)
        assertEquals(1.5, leicht(2.0, ExerciseCategory.FREIHANTEL), 0.0)
        assertEquals(0.0, leicht(0.0, ExerciseCategory.EIGENGEWICHT), 0.0)
    }
}
