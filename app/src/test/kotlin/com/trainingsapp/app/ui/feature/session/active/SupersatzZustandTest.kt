package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.session.SupersatzSchritt
import com.trainingsapp.app.domain.session.UebungsStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class SupersatzZustandTest {
    private fun block(id: Long, planId: Long = id, status: UebungsStatus = UebungsStatus.AKTIV, pause: Int? = null) = UebungsBlock(
        PlanExercise(
            id = planId,
            planId = 1,
            exercise = Exercise(id = id, name = "Ü$id", muskelgruppe = MuscleGroup.entries.first(), kategorie = ExerciseCategory.FREIHANTEL),
            reihenfolge = id.toInt(),
            supersatzGruppe = 1,
            pausenSekunden = pause,
        ),
        status,
    )

    private fun satz(id: Long, typ: SatzTyp = SatzTyp.NORMAL) =
        SetEntry(sessionId = 1, exerciseId = id, exerciseName = "Ü$id", satzNummer = 1, gewichtKg = 50.0, wiederholungen = 8, satzTyp = typ)

    private fun zustand(bloecke: List<UebungsBlock>, vararg saetze: SetEntry) =
        ActiveSessionUiState(sessionId = 1, bloecke = bloecke, loggedSets = saetze.toList())

    @Test
    fun `Dropsaetze zaehlen nicht als Runde`() {
        val z = zustand(listOf(block(1), block(2)), satz(1), satz(2), satz(2, SatzTyp.DROPSATZ))
        assertEquals(1, z.supersatzRunden(2))
        assertEquals(SupersatzSchritt(1, pause = true), z.supersatzSchritt(2, 1))
    }

    @Test
    fun `Ersatzuebung fuehrt die Runden der ersetzten fort`() {
        val z = zustand(listOf(block(1, status = UebungsStatus.ERSETZT), block(3, planId = 1), block(2)), satz(1), satz(2))
        assertEquals(1, z.supersatzRunden(3))
        assertEquals(SupersatzSchritt(2, pause = false), z.supersatzSchritt(3, 2))
        assertEquals(listOf("Ü2"), z.supersatzPartner(z.bloecke[1]))
        assertEquals(emptyList<String>(), z.supersatzPartner(z.bloecke[0]))
    }

    @Test
    fun `nach der Runde gilt die laengste geplante Pause`() {
        assertEquals(120, zustand(listOf(block(1, pause = 120), block(2))).supersatzPause(1))
    }
}
