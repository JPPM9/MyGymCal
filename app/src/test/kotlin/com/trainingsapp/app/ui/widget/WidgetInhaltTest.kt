package com.trainingsapp.app.ui.widget

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class WidgetInhaltTest {
    private val montag = LocalDate.of(2026, 12, 21)
    private val push = TrainingPlan(id = 1, name = "Push", wochentage = setOf(Weekday.MONTAG))

    private fun inhalt(sessions: List<WorkoutSession> = emptyList(), ziel: Int? = 2400, gegessen: Int = 900, plaene: List<TrainingPlan> = listOf(push)) =
        widgetInhalt(montag, plaene, sessions, ziel, gegessen, ZoneOffset.UTC)

    @Test fun `heutiger Plan und uebrige Kalorien`() {
        assertEquals(WidgetInhalt("Heute · Montag 21.12.", "Push", "Noch 1.500 kcal"), inhalt())
    }

    @Test fun `nach dem Training, ueber dem Ziel, ohne Profil und ohne Plan`() {
        val heute = WorkoutSession(startZeit = Instant.parse("2026-12-21T08:00:00Z"), istAbgeschlossen = true)
        assertEquals("Heute trainiert ✓", inhalt(sessions = listOf(heute)).training)
        assertEquals("100 kcal über dem Ziel", inhalt(gegessen = 2500).kalorien)
        assertEquals("Kein Kalorienziel gewählt", inhalt(ziel = null).kalorien)
        assertEquals("Trainingsfrei", inhalt(plaene = emptyList()).training)
    }
}
