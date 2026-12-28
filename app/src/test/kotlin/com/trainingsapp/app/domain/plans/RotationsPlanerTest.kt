package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RotationsPlanerTest {

    private fun plan(id: Long, name: String, rotation: Boolean = true, archiviert: Boolean = false) =
        TrainingPlan(id = id, name = name, inRotation = rotation, istArchiviert = archiviert)

    private fun session(id: Long, planId: Long?, tag: Long, abgeschlossen: Boolean = true) = WorkoutSession(
        id = id, planId = planId, startZeit = Instant.EPOCH.plusSeconds(tag * 86_400), istAbgeschlossen = abgeschlossen,
    )

    private val a = plan(1, "Ganzkörper A")
    private val b = plan(2, "Ganzkörper B")
    private val c = plan(3, "Ganzkörper C")

    @Test
    fun `Reihenfolge nach Name, ohne Nicht-Rotationsplaene und archivierte`() {
        val plaene = listOf(c, plan(4, "Oberkörper", rotation = false), a, plan(5, "alt", archiviert = true), b)
        assertEquals(listOf("Ganzkörper A", "Ganzkörper B", "Ganzkörper C"), RotationsPlaner.reihenfolge(plaene).map { it.name })
    }

    @Test
    fun `ohne Rotation kein naechster Plan`() {
        assertNull(RotationsPlaner.naechster(listOf(plan(1, "Tag1", rotation = false)), emptyList()))
        assertNull(RotationsPlaner.naechster(emptyList(), emptyList()))
    }

    @Test
    fun `ohne Training beginnt die Rotation beim ersten Plan`() {
        assertEquals(a, RotationsPlaner.naechster(listOf(c, b, a), emptyList()))
    }

    @Test
    fun `nach A kommt B, nach C wieder A`() {
        val plaene = listOf(a, b, c)
        assertEquals(b, RotationsPlaner.naechster(plaene, listOf(session(1, 1, tag = 1))))
        assertEquals(c, RotationsPlaner.naechster(plaene, listOf(session(1, 1, 1), session(2, 2, 3))))
        assertEquals(a, RotationsPlaner.naechster(plaene, listOf(session(1, 1, 1), session(2, 2, 3), session(3, 3, 5))))
    }

    @Test
    fun `entscheidend ist das zuletzt trainierte, nicht die Reihenfolge der Liste`() {
        val sessions = listOf(session(3, 3, tag = 9), session(1, 1, tag = 2), session(2, 2, tag = 5))
        assertEquals(a, RotationsPlaner.naechster(listOf(a, b, c), sessions))
    }

    @Test
    fun `fremde Plaene, freie Trainings und offene Sessions verschieben die Rotation nicht`() {
        val sessions = listOf(
            session(1, 1, tag = 1),
            session(2, 99, tag = 3), // anderer Plan
            session(3, null, tag = 4), // freies Training
            session(4, 2, tag = 5, abgeschlossen = false), // nicht beendet
        )
        assertEquals(b, RotationsPlaner.naechster(listOf(a, b, c), sessions))
    }

    @Test
    fun `Plan mit Wochentagen kann zusaetzlich in der Rotation stehen, Wochentage bleiben erhalten`() {
        val gemischt = a.copy(wochentage = setOf(Weekday.MONTAG))
        assertEquals(setOf(Weekday.MONTAG), RotationsPlaner.reihenfolge(listOf(gemischt)).single().wochentage)
    }
}
