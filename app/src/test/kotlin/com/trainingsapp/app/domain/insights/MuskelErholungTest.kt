package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class MuskelErholungTest {

    private val jetzt = Instant.parse("2026-10-18T12:00:00Z")

    private val uebungen = mapOf(
        1L to Exercise(id = 1, name = "Bankdrücken", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL),
        2L to Exercise(id = 2, name = "Kniebeugen", muskelgruppe = MuscleGroup.BEINE, kategorie = ExerciseCategory.FREIHANTEL),
        3L to Exercise(id = 3, name = "Burpees", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.EIGENGEWICHT),
    )

    private fun satz(uebung: Long, vorStunden: Long, typ: SatzTyp = SatzTyp.NORMAL) = SetEntry(
        sessionId = 1, exerciseId = uebung, exerciseName = "x", satzNummer = 1, gewichtKg = 50.0, wiederholungen = 8,
        timestamp = jetzt.minus(Duration.ofHours(vorStunden)), satzTyp = typ,
    )

    private fun status(sets: List<SetEntry>, gruppe: MuscleGroup) =
        MuskelErholung.berechne(sets, uebungen, jetzt).first { it.gruppe == gruppe }

    @Test
    fun `Ganzkoerper ist keine eigene Zeile, alle anderen Gruppen schon`() {
        val gruppen = MuskelErholung.berechne(emptyList(), uebungen, jetzt).map { it.gruppe }
        assertFalse(MuscleGroup.GANZKOERPER in gruppen)
        assertEquals(MuscleGroup.entries.size - 1, gruppen.size)
    }

    @Test
    fun `ohne Saetze steht die Gruppe auf noch nie`() {
        val brust = status(emptyList(), MuscleGroup.BRUST)
        assertEquals(ErholungsStatus.NOCH_NIE, brust.status)
        assertNull(brust.letzterSatz)
        assertEquals(0, brust.saetzeLetzte7Tage)
    }

    @Test
    fun `Grenzen 48 Stunden und 7 Tage`() {
        assertEquals(ErholungsStatus.BELASTET, status(listOf(satz(1, 47)), MuscleGroup.BRUST).status)
        assertEquals(ErholungsStatus.ERHOLT, status(listOf(satz(1, 48)), MuscleGroup.BRUST).status)
        assertEquals(ErholungsStatus.ERHOLT, status(listOf(satz(1, 24 * 7 - 1)), MuscleGroup.BRUST).status)
        assertEquals(ErholungsStatus.LANGE_NICHT, status(listOf(satz(1, 24 * 7)), MuscleGroup.BRUST).status)
    }

    @Test
    fun `Aufwaermsaetze zaehlen weder fuer die Ampel noch fuer die Saetze`() {
        val nurAufwaermen = status(listOf(satz(1, 2, SatzTyp.AUFWAERMSATZ)), MuscleGroup.BRUST)
        assertEquals(ErholungsStatus.NOCH_NIE, nurAufwaermen.status)
        assertEquals(0, nurAufwaermen.saetzeLetzte7Tage)
    }

    @Test
    fun `Saetze dieser Woche und der Vorwoche werden getrennt gezaehlt`() {
        val sets = listOf(satz(1, 10), satz(1, 30), satz(1, 24 * 6), satz(1, 24 * 8), satz(1, 24 * 13), satz(1, 24 * 15))
        val brust = status(sets, MuscleGroup.BRUST)
        assertEquals(3, brust.saetzeLetzte7Tage)
        assertEquals(2, brust.saetzeVorwoche)
        assertEquals(jetzt.minus(Duration.ofHours(10)), brust.letzterSatz)
    }

    @Test
    fun `Gruppen sind unabhaengig und Ganzkoerper-Uebungen fallen weg`() {
        val sets = listOf(satz(1, 5), satz(3, 1), satz(99, 1))
        assertEquals(ErholungsStatus.BELASTET, status(sets, MuscleGroup.BRUST).status)
        assertEquals(ErholungsStatus.NOCH_NIE, status(sets, MuscleGroup.BEINE).status)
    }
}
