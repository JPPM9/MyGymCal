package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class StrukturBilanzTest {

    private val jetzt = Instant.parse("2026-10-19T12:00:00Z")

    private fun uebung(id: Long, gruppe: MuscleGroup, untergruppe: String? = null) =
        Exercise(id = id, name = "U$id", muskelgruppe = gruppe, untergruppe = untergruppe, kategorie = ExerciseCategory.FREIHANTEL)

    private val uebungen = listOf(
        uebung(1, MuscleGroup.BRUST),
        uebung(2, MuscleGroup.RUECKEN),
        uebung(3, MuscleGroup.BEINE),
        uebung(4, MuscleGroup.SCHULTERN, "Seitliche Schulter"),
        uebung(5, MuscleGroup.SCHULTERN, "Hintere Schulter"),
        uebung(6, MuscleGroup.ARME, "Trizeps"),
        uebung(7, MuscleGroup.ARME, "Bizeps"),
        uebung(8, MuscleGroup.ARME, null),
        uebung(9, MuscleGroup.BAUCH),
    ).associateBy { it.id }

    private fun saetze(uebung: Long, anzahl: Int, vorTagen: Long = 1, typ: SatzTyp = SatzTyp.NORMAL) = List(anzahl) {
        SetEntry(
            sessionId = 1, exerciseId = uebung, exerciseName = "x", satzNummer = it + 1, gewichtKg = 50.0, wiederholungen = 8,
            timestamp = jetzt.minus(Duration.ofDays(vorTagen)), satzTyp = typ,
        )
    }

    private fun bilanz(sets: List<SetEntry>) = StrukturBilanzRechner.berechne(sets, uebungen, jetzt)

    @Test
    fun `Einteilung nach Muskelgruppe und Untergruppe`() {
        assertEquals(Bewegungsmuster.DRUECKEN, StrukturBilanzRechner.muster(uebungen.getValue(1)))
        assertEquals(Bewegungsmuster.ZIEHEN, StrukturBilanzRechner.muster(uebungen.getValue(2)))
        assertEquals(Bewegungsmuster.BEINE, StrukturBilanzRechner.muster(uebungen.getValue(3)))
        assertEquals(Bewegungsmuster.DRUECKEN, StrukturBilanzRechner.muster(uebungen.getValue(4)))
        assertEquals(Bewegungsmuster.ZIEHEN, StrukturBilanzRechner.muster(uebungen.getValue(5)))
        assertEquals(Bewegungsmuster.DRUECKEN, StrukturBilanzRechner.muster(uebungen.getValue(6)))
        assertEquals(Bewegungsmuster.ZIEHEN, StrukturBilanzRechner.muster(uebungen.getValue(7)))
        assertEquals(Bewegungsmuster.SONSTIGE, StrukturBilanzRechner.muster(uebungen.getValue(8)))
        assertEquals(Bewegungsmuster.SONSTIGE, StrukturBilanzRechner.muster(uebungen.getValue(9)))
    }

    @Test
    fun `eigene Arm-Uebungen ohne Untergruppe werden ueber den Namen eingeordnet`() {
        fun arm(name: String) = Exercise(id = 50, name = name, muskelgruppe = MuscleGroup.ARME, kategorie = ExerciseCategory.FREIHANTEL)
        assertEquals(Bewegungsmuster.ZIEHEN, StrukturBilanzRechner.muster(arm("Bizeps")))
        assertEquals(Bewegungsmuster.ZIEHEN, StrukturBilanzRechner.muster(arm("Kurzhantel Curls")))
        assertEquals(Bewegungsmuster.DRUECKEN, StrukturBilanzRechner.muster(arm("Trizeps Pushdown")))
        assertEquals(Bewegungsmuster.DRUECKEN, StrukturBilanzRechner.muster(arm("Dips")))
        assertEquals(Bewegungsmuster.SONSTIGE, StrukturBilanzRechner.muster(arm("Unterarme")))
    }

    @Test
    fun `zaehlt Saetze der letzten 28 Tage ohne Aufwaermsaetze`() {
        val sets = saetze(1, 10) + saetze(6, 2) + saetze(2, 8) + saetze(3, 5) +
            saetze(1, 4, vorTagen = 40) + saetze(1, 3, typ = SatzTyp.AUFWAERMSATZ) + saetze(9, 6)
        val b = bilanz(sets)
        assertEquals(12, b.druecken)
        assertEquals(8, b.ziehen)
        assertEquals(5, b.beine)
        assertEquals(20, b.oberkoerper)
    }

    @Test
    fun `ohne Daten kein Hinweis`() {
        val b = bilanz(emptyList())
        assertFalse(b.hatDaten)
        assertTrue(b.hinweise.isEmpty())
    }

    @Test
    fun `ausgeglichenes Verhaeltnis bleibt ohne Hinweis`() {
        val b = bilanz(saetze(1, 10) + saetze(2, 9) + saetze(3, 10))
        assertTrue(b.hinweise.isEmpty())
    }

    @Test
    fun `deutliches Uebergewicht beim Druecken oder Ziehen wird genannt`() {
        val druecken = bilanz(saetze(1, 15) + saetze(2, 8) + saetze(3, 12)).hinweise
        assertEquals(1, druecken.size)
        assertTrue(druecken.single().startsWith("Drücken überwiegt"))
        val ziehen = bilanz(saetze(2, 15) + saetze(1, 8) + saetze(3, 12)).hinweise
        assertTrue(ziehen.single().startsWith("Ziehen überwiegt"))
    }

    @Test
    fun `zu wenig Beine gegenueber dem Oberkoerper wird genannt`() {
        val hinweise = bilanz(saetze(1, 10) + saetze(2, 10) + saetze(3, 6)).hinweise
        assertEquals(listOf("Beine bekommen weniger als halb so viele Sätze wie der Oberkörper (6 zu 20)."), hinweise)
    }

    @Test
    fun `bei wenig Saetzen kein Hinweis`() {
        assertTrue(bilanz(saetze(1, 9) + saetze(2, 1)).hinweise.isEmpty())
    }
}
