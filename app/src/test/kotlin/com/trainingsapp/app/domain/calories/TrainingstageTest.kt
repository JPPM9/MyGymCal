package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TrainingstageTest {

    // Donnerstag, 01.10.2026
    private val heute = LocalDate.of(2026, 10, 1)

    @Test
    fun `eingetragene Aktivitaet macht auch einen planfreien Tag zum Trainingstag`() {
        val plan = TrainingPlan(id = 1, name = "Push", wochentage = setOf(Weekday.MONTAG))
        val kontext = Trainingstage.kontext(
            training = TrainingProfile(),
            plaene = listOf(plan),
            abgeschlosseneSessions = emptyList(),
            heute = heute,
            aktivitaetstage = setOf(heute),
        )
        assertEquals(true, kontext.heuteIstTrainingstag)
    }

    @Test
    fun `planfreier Tag ohne Einheit und Aktivitaet ist Ruhetag`() {
        val plan = TrainingPlan(id = 1, name = "Push", wochentage = setOf(Weekday.MONTAG))
        val kontext = Trainingstage.kontext(
            training = TrainingProfile(),
            plaene = listOf(plan),
            abgeschlosseneSessions = emptyList(),
            heute = heute,
            aktivitaetstage = setOf(heute.minusDays(1)),
        )
        assertEquals(false, kontext.heuteIstTrainingstag)
    }

    @Test
    fun `Rotation ohne Einheit und Aktivitaet heute laesst Trainingstag offen`() {
        val rotation = TrainingPlan(id = 1, name = "A", wochentage = emptySet(), inRotation = true)
        val kontext = Trainingstage.kontext(
            training = TrainingProfile(),
            plaene = listOf(rotation),
            abgeschlosseneSessions = emptyList(),
            heute = heute,
        )
        assertNull(kontext.heuteIstTrainingstag)
    }

    @Test
    fun `abgeschlossene Einheit heute macht auch Rotationstag zum Trainingstag`() {
        val rotation = TrainingPlan(id = 1, name = "A", wochentage = emptySet(), inRotation = true)
        val session = WorkoutSession(
            id = 1,
            startZeit = heute.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
            istAbgeschlossen = true,
        )
        val kontext = Trainingstage.kontext(
            training = TrainingProfile(),
            plaene = listOf(rotation),
            abgeschlosseneSessions = listOf(session),
            heute = heute,
        )
        assertEquals(true, kontext.heuteIstTrainingstag)
    }
}
