package com.trainingsapp.app.domain.progression

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ProgressionTest {

    private val heute = LocalDate.of(2026, 10, 1)

    private fun satz(session: Long, tageZurueck: Long, kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL) = SetEntry(
        sessionId = session,
        exerciseId = 1,
        exerciseName = "Bankdrücken",
        satzNummer = 1,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = heute.minusDays(tageZurueck).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
        satzTyp = typ,
    )

    @Test
    fun `Zielbereich wird aus Plantext gelesen`() {
        assertEquals(8..12, NextStepAdvisor.zielbereich("8–12"))
        assertEquals(8..12, NextStepAdvisor.zielbereich("8-12"))
        assertEquals(10..10, NextStepAdvisor.zielbereich("10"))
        assertNull(NextStepAdvisor.zielbereich("bis Versagen"))
        assertNull(NextStepAdvisor.zielbereich(null))
    }

    @Test
    fun `oberes Ende in allen Saetzen erreicht fuehrt zu mehr Gewicht`() {
        val vorher = listOf(satz(1, 3, 80.0, 12), satz(1, 3, 80.0, 12), satz(1, 3, 60.0, 15, SatzTyp.DROPSATZ))
        val schritt = NextStepAdvisor.vorschlag(vorher, "8–12", ExerciseCategory.FREIHANTEL)!!
        assertEquals(82.5, schritt.gewichtKg, 0.0)
        assertEquals(8, schritt.wiederholungen)
        assertEquals("Heute: 82,5 kg × 8 versuchen", schritt.text)
    }

    @Test
    fun `Maschinen werden in 5-kg-Schritten gesteigert`() {
        val schritt = NextStepAdvisor.vorschlag(listOf(satz(1, 3, 50.0, 12)), "10–12", ExerciseCategory.MASCHINE)!!
        assertEquals(55.0, schritt.gewichtKg, 0.0)
    }

    @Test
    fun `sonst eine Wiederholung mehr beim gleichen Gewicht`() {
        val vorher = listOf(satz(1, 3, 80.0, 10), satz(1, 3, 80.0, 9))
        val schritt = NextStepAdvisor.vorschlag(vorher, "8–12", ExerciseCategory.FREIHANTEL)!!
        assertEquals(80.0, schritt.gewichtKg, 0.0)
        assertEquals(10, schritt.wiederholungen)
    }

    @Test
    fun `Eigengewicht steigert nur Wiederholungen`() {
        val schritt = NextStepAdvisor.vorschlag(listOf(satz(1, 3, 0.0, 15)), "10–15", ExerciseCategory.EIGENGEWICHT)!!
        assertEquals(16, schritt.wiederholungen)
        assertEquals("Heute: 16 Wdh. versuchen", schritt.text)
    }

    @Test
    fun `zweimal unter dem Zielbereich fuehrt zu weniger Gewicht`() {
        fun vorschlag(davor: List<SetEntry>) =
            NextStepAdvisor.vorschlag(listOf(satz(2, 3, 80.0, 6)), "8–12", ExerciseCategory.FREIHANTEL, davor)!!

        val leichter = vorschlag(listOf(satz(1, 6, 80.0, 7)))
        assertEquals(70.0, leichter.gewichtKg, 0.0)
        assertEquals(12, leichter.wiederholungen)
        assertEquals(true, leichter.leichter)

        // Erst einmal verfehlt, davor geschafft, oder davor mit anderem Gewicht: weiter mit 80 kg.
        for (davor in listOf(emptyList(), listOf(satz(1, 6, 80.0, 8)), listOf(satz(1, 6, 77.5, 7)))) {
            assertEquals(80.0, vorschlag(davor).gewichtKg, 0.0)
            assertEquals(7, vorschlag(davor).wiederholungen)
        }
    }

    @Test
    fun `ohne Zielbereich oder Vortraining kein Vorschlag`() {
        assertNull(NextStepAdvisor.vorschlag(listOf(satz(1, 3, 80.0, 10)), null, ExerciseCategory.FREIHANTEL))
        assertNull(NextStepAdvisor.vorschlag(emptyList(), "8–12", ExerciseCategory.FREIHANTEL))
    }

    @Test
    fun `Fortschritt vergleicht mit dem Stand vor vier Wochen`() {
        val sets = listOf(
            satz(1, 40, 70.0, 8),
            satz(2, 30, 72.5, 8),
            satz(3, 10, 77.5, 8),
            satz(4, 2, 75.0, 8),
            satz(4, 2, 80.0, 3, SatzTyp.DROPSATZ),
        )
        val f = UebungsFortschrittRechner.berechne(sets, 1, heute)
        assertEquals(72.5, f.vorVierWochen!!.gewichtKg, 0.0)
        assertEquals(75.0, f.letztes!!.gewichtKg, 0.0)
        assertEquals(77.5, f.bestwert!!.gewichtKg, 0.0)
        assertEquals(4, f.verlauf.size)
    }
}
