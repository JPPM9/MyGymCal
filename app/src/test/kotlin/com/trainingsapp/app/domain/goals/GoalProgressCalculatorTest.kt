package com.trainingsapp.app.domain.goals

import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalProgressCalculatorTest {

    private val tag = LocalDate.of(2026, 10, 1)
    private val daten = listOf(
        BodyMetricEntry(datum = tag, gewichtKg = 80.0),
        BodyMetricEntry(datum = tag.plusDays(1), bauchumfangCm = 90.0),
    )

    private fun abnehmen(start: Double, ziel: Double = 75.0) =
        Goal(titel = "Abnehmen", typ = GoalTyp.KOERPERGEWICHT, zielwert = ziel, startwert = start, einheit = "kg", richtung = GoalRichtung.ABWAERTS)

    @Test
    fun startwertKommtAusDemLetztenEintragMitDiesemWert() {
        assertEquals(80.0, GoalProgressCalculator.neuesterWert(daten) { it.gewichtKg }!!, 0.0)
        assertNull(GoalProgressCalculator.neuesterWert(daten) { it.koerperfettProzent })
    }

    @Test
    fun ohneStartwertGibtEsKeinenProzentwert() {
        assertNull(GoalProgressCalculator.calculate(abnehmen(start = 0.0), daten, emptyList()).fortschrittProzent)
        assertEquals(100, GoalProgressCalculator.calculate(abnehmen(start = 0.0, ziel = 85.0), daten, emptyList()).fortschrittProzent)
        assertEquals(50, GoalProgressCalculator.calculate(abnehmen(start = 85.0), daten, emptyList()).fortschrittProzent)
    }
}
