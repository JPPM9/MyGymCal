package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

class MonatsrueckblickTest {

    private val bank = Exercise(id = 1, name = "Bankdrücken", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL)

    private fun einheit(id: Long, start: String, minuten: Int) =
        WorkoutSession(id = id, startZeit = Instant.parse(start), dauerSekunden = minuten * 60, istAbgeschlossen = true)

    private fun satz(session: Long, zeit: String, kg: Double, typ: SatzTyp = SatzTyp.NORMAL) = SetEntry(
        sessionId = session, exerciseId = 1, exerciseName = "Bankdrücken", satzNummer = 1,
        gewichtKg = kg, wiederholungen = 10, timestamp = Instant.parse(zeit), satzTyp = typ,
    )

    @Test
    fun rechnetJeMonatOhneAufwaermsaetze() {
        val ergebnis = MonatsrueckblickRechner.berechne(
            sessions = listOf(einheit(1, "2026-11-30T10:00:00Z", 30), einheit(2, "2026-12-01T10:00:00Z", 45)),
            sets = listOf(
                satz(1, "2026-11-30T10:05:00Z", 50.0),
                satz(2, "2026-12-01T10:02:00Z", 100.0, SatzTyp.AUFWAERMSATZ),
                satz(2, "2026-12-01T10:05:00Z", 60.0),
            ),
            uebungen = mapOf(1L to bank),
            zone = ZoneOffset.UTC,
        )

        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), ergebnis.map { it.monat })
        val dezember = ergebnis.first()
        assertEquals(1, dezember.trainings)
        assertEquals(45, dezember.minuten)
        assertEquals(1, dezember.saetze)
        assertEquals(600.0, dezember.volumenKg, 0.0)
        assertEquals(1, dezember.rekorde) // 60 kg schlagen die 50 kg aus dem November
        assertEquals("Bankdrücken", dezember.haeufigsteUebung)
        assertEquals(mapOf(MuscleGroup.BRUST to 1), dezember.saetzeJeMuskel)
    }

    @Test
    fun umbenannteUebungZaehltAlsEine() {
        val alt = satz(1, "2026-12-01T10:05:00Z", 50.0).copy(exerciseName = "Bank")
        val ergebnis = MonatsrueckblickRechner.berechne(
            listOf(einheit(1, "2026-12-01T10:00:00Z", 30)), listOf(alt, satz(1, "2026-12-01T10:09:00Z", 50.0)), mapOf(1L to bank), ZoneOffset.UTC,
        )
        assertEquals("Bankdrücken", ergebnis.single().haeufigsteUebung)
    }

    @Test
    fun ohneTrainingGibtEsKeinenMonat() {
        assertEquals(emptyList<Monatsrueckblick>(), MonatsrueckblickRechner.berechne(emptyList(), emptyList(), emptyMap(), ZoneOffset.UTC))
    }
}
