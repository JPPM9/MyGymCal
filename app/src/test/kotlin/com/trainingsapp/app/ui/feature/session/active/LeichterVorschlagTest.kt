package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.history.TrendRichtung
import org.junit.Assert.assertEquals
import org.junit.Test

class LeichterVorschlagTest {
    private val uebung = PlanExercise(
        id = 1,
        planId = 1,
        exercise = Exercise(id = 1, name = "Kniebeuge", muskelgruppe = MuscleGroup.entries.first(), kategorie = ExerciseCategory.FREIHANTEL),
        reihenfolge = 0,
        zielWiederholungen = "8-10",
    )

    private fun satz(id: Long, session: Long, kg: Double, wdh: Int) =
        SetEntry(id = id, sessionId = session, exerciseId = 1, exerciseName = "Kniebeuge", satzNummer = 1, gewichtKg = kg, wiederholungen = wdh)

    private fun richtung(davor: SetEntry) = ActiveSessionUiState(
        sessionId = 3,
        loggedSets = listOf(satz(9, 3, 82.5, 9)),
        previousSets = mapOf(1L to listOf(satz(2, 2, 92.5, 6))),
        davorSets = mapOf(1L to listOf(davor)),
    ).trendsFor(uebung).getValue(9).richtung

    @Test
    fun `empfohlenes leichteres Gewicht ist neutral, freiwillig weniger bleibt ein Rueckgang`() {
        assertEquals(TrendRichtung.GLEICH, richtung(satz(1, 1, 92.5, 5)))
        assertEquals(TrendRichtung.RUNTER, richtung(satz(1, 1, 92.5, 8)))
    }
}
