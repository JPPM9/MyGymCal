package com.trainingsapp.app.ui.feature.dashboard

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class DashboardBerechnungTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun `heuteEintraege zeigt Wochentagsplaene vor Rotation und vermeidet Dopplung`() {
        val montag = LocalDate.of(2026, 11, 2) // Montag
        val push = TrainingPlan(id = 1, name = "Push", wochentage = setOf(Weekday.MONTAG))
        val pull = TrainingPlan(id = 2, name = "Pull", inRotation = true)

        val beide = heuteEintraege(listOf(push), pull, montag)
        assertEquals(listOf("Heute · Montag" to "Push", "Als nächstes · Rotation" to "Pull"), beide.map { it.kopfzeile to it.plan.name })

        val doppelt = heuteEintraege(listOf(push), push, montag)
        assertEquals(1, doppelt.size)
        assertEquals("Push", doppelt.single().plan.name)
    }

    @Test
    fun `berechneDashboardUiState zeigt Wochenrueckblick nur So und Mo`() {
        val sonntag = LocalDate.of(2026, 11, 8)
        val montag = LocalDate.of(2026, 11, 9)
        val dienstag = LocalDate.of(2026, 11, 10)
        val plan = TrainingPlan(id = 1, name = "Ganzkörper", wochentage = setOf(Weekday.MONTAG, Weekday.FREITAG))
        val session = WorkoutSession(
            id = 1,
            startZeit = sonntag.atTime(10, 0).toInstant(zone),
            istAbgeschlossen = true,
        )
        val aktivitaet = Aktivitaet(datum = montag, sportart = Sportart.JOGGEN, minuten = 30)

        val amMontag = berechneDashboardUiState(montag, listOf(plan), listOf(session), null, listOf(aktivitaet), zone)
        assertEquals(0, amMontag.serieWochen) // Ziel 2 pro Woche, nur eine Einheit
        assertTrue(amMontag.zeigeWochenrueckblick)
        assertEquals(7, amMontag.weekOverview.size)
        assertTrue(amMontag.weekOverview.first().hasPlannedTraining)
        assertTrue(amMontag.weekOverview.first().hasCompletedSession)

        val amSonntag = berechneDashboardUiState(sonntag, listOf(plan), listOf(session), null, emptyList(), zone)
        assertTrue(amSonntag.zeigeWochenrueckblick)

        val amDienstag = berechneDashboardUiState(dienstag, listOf(plan), listOf(session), null, listOf(aktivitaet), zone)
        assertFalse(amDienstag.zeigeWochenrueckblick)
    }

    @Test
    fun `Wochenziel kommt aus dem Profil und zaehlt Einheiten wie die Statistik`() {
        val sonntag = LocalDate.of(2026, 11, 8)
        val plan = TrainingPlan(id = 1, name = "Ganzkörper", wochentage = setOf(Weekday.MONTAG, Weekday.FREITAG))
        val sessions = listOf(1L to 1, 2L to 3, 3L to 3).map { (id, tag) ->
            // Der 1.11. liegt in der Vorwoche; am 3.11. gab es zwei Einheiten.
            WorkoutSession(id = id, startZeit = LocalDate.of(2026, 11, tag).atTime(8 + id.toInt(), 0).toInstant(zone), istAbgeschlossen = true)
        }
        val fussball = Aktivitaet(datum = sonntag, sportart = Sportart.JOGGEN, minuten = 30)

        val mitProfil = berechneDashboardUiState(sonntag, listOf(plan), sessions, null, listOf(fussball), zone, TrainingProfile(einheitenProWoche = 3))
        assertEquals(2 to 3, mitProfil.einheitenDieseWoche to mitProfil.wochenziel)
        assertEquals(0, mitProfil.serieWochen)

        val nurPlan = berechneDashboardUiState(sonntag, listOf(plan), sessions, null, emptyList(), zone)
        assertEquals(2, nurPlan.wochenziel)
        assertEquals(1, nurPlan.serieWochen)
    }
}
