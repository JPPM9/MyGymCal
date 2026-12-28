package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class SatzVorschlagTest {
    private fun zeit(tag: Int) = Instant.ofEpochSecond(tag * 86_400L)
    private val sessions = (1L..3L).map { WorkoutSession(id = it, planId = 7, startZeit = zeit(it.toInt()), istAbgeschlossen = true) }
    private val plaene = listOf(TrainingPlan(id = 7, name = "Push"))

    private fun saetze(vararg jeEinheit: Int) = jeEinheit.flatMapIndexed { i, anzahl ->
        List(anzahl) {
            SetEntry(
                sessionId = i + 1L, exerciseId = 1, exerciseName = "Bankdrücken", satzNummer = it + 1,
                gewichtKg = 80.0, wiederholungen = 8, timestamp = zeit(i + 1),
            )
        }
    }

    private fun vorschlag(saetze: List<SetEntry>, ziel: Int?) =
        SatzVorschlagRechner.berechne(1, sessions, saetze, plaene, mapOf(7L to listOf(PlanExerciseSummary(1, ziel, null))))

    @Test fun `ein Satz mehr, wenn die Vorgabe dreimal trainiert wurde`() {
        assertEquals(SatzVorschlag(7, "Push", 1, "Bankdrücken", 3), vorschlag(saetze(3, 3, 3), 3))
    }

    @Test fun `kein Vorschlag, solange die erhoehte Vorgabe nicht dreimal trainiert wurde`() {
        assertNull(vorschlag(saetze(3, 3, 3), 4))
        assertNull(vorschlag(saetze(3, 4, 4), 4))
        assertNull(vorschlag(saetze(4, 4, 4), 3))
    }

    @Test fun `nicht ueber fuenf Saetze, nicht ohne Vorgabe, nicht mit zu wenigen Einheiten`() {
        assertNull(vorschlag(saetze(5, 5, 5), 5))
        assertNull(vorschlag(saetze(3, 3, 3), null))
        assertNull(vorschlag(saetze(3, 3), 3))
    }

    @Test fun `kein Vorschlag bei wachsendem Volumen oder langer Pause`() {
        val mehrWiederholungen = saetze(3, 3, 3).mapIndexed { i, s -> if (i == 7) s.copy(wiederholungen = 9) else s }
        assertNull(vorschlag(mehrWiederholungen, 3))
        val pause = saetze(3, 3, 3).map { if (it.sessionId == 1L) it.copy(timestamp = zeit(-60)) else it }
        assertNull(vorschlag(pause, 3))
    }

    @Test fun `ein Dropsatz zaehlt zur Vorgabe`() {
        val mitDrop = saetze(4, 3, 3).mapIndexed { i, s -> if (i == 3) s.copy(satzTyp = SatzTyp.DROPSATZ, gewichtKg = 60.0) else s }
        assertNull(vorschlag(mitDrop, 3))
    }

    @Test fun `alle Einheiten muessen aus demselben Plan stammen, die Uebung darf darin nur einmal stehen`() {
        val gemischt = sessions.map { if (it.id == 1L) it.copy(planId = 8) else it }
        val vorgabe = PlanExerciseSummary(1, 3, null)
        assertNull(SatzVorschlagRechner.berechne(1, gemischt, saetze(3, 3, 3), plaene, mapOf(7L to listOf(vorgabe))))
        assertNull(SatzVorschlagRechner.berechne(1, sessions, saetze(3, 3, 3), plaene, mapOf(7L to listOf(vorgabe, vorgabe))))
    }

    @Test fun `ohne aktiven Plan in der letzten Einheit kein Vorschlag`() {
        assertNull(SatzVorschlagRechner.berechne(1, sessions, saetze(3, 3, 3), emptyList(), emptyMap()))
    }
}
