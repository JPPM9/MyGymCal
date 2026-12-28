package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.Weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieCalculatorTest {

    private val profil = UserProfile(alterJahre = 30, koerpergroesseCm = 180.0, gewichtKg = 80.0)

    private fun ziel(trainingstage: Int?, art: Ernaehrungsziel = Ernaehrungsziel.ERHALT) =
        CalorieCalculator.calculate(profil, emptyList(), trainingstage)!!.ziele.first { it.ziel == art }

    @Test
    fun `eine uebernommene Korrektur verschiebt den Verbrauch, aber kein Ziel unter den Grundumsatz`() {
        fun rechne(anpassung: Int?) = CalorieCalculator.calculate(profil.copy(kcalAnpassung = anpassung), emptyList())!!
        fun CalorieResult.fuer(art: Ernaehrungsziel) = ziele.first { it.ziel == art }.kalorien
        val ohne = rechne(null)

        val weniger = rechne(-200)
        assertEquals(ohne.tdee.gesamtumsatz - 200, weniger.tdee.gesamtumsatz)
        assertEquals(ohne.fuer(Ernaehrungsziel.ERHALT) - 200, weniger.fuer(Ernaehrungsziel.ERHALT))

        // Sitzend ohne Sport liegen nur 20 % zwischen Grundumsatz und Gesamtumsatz.
        assertEquals(ohne.tdee.grundumsatz, rechne(-2000).tdee.gesamtumsatz)
        assertEquals(ohne.tdee.grundumsatz, rechne(-2000).fuer(Ernaehrungsziel.ERHALT))
        // Ein Ziel, das schon darunter liegt, wird nicht angehoben und nicht weiter gesenkt.
        assertEquals(ohne.fuer(Ernaehrungsziel.MINI_CUT), weniger.fuer(Ernaehrungsziel.MINI_CUT))
    }

    @Test
    fun `die Korrektur ruht, wenn sich die Schaetzung dahinter deutlich aendert`() {
        fun anpassung(p: UserProfile) = CalorieCalculator.calculate(p, emptyList())!!.tdee.anpassung
        val basis = CalorieCalculator.calculate(profil, emptyList())!!.tdee.alltagsUmsatz
        val mit = profil.copy(kcalAnpassung = -200, kcalAnpassungBasis = basis)

        assertEquals(-200, anpassung(mit))
        assertEquals(-200, anpassung(mit.copy(gewichtKg = 83.0)))
        assertEquals(0, anpassung(mit.copy(schritteProTag = 12_000)))
    }

    @Test
    fun `Wochenschnitt aus Trainings- und Ruhetag bleibt das Ziel`() {
        for (t in 1..6) {
            val z = ziel(t)
            val aufteilung = z.tagesaufteilung!!
            val schnitt = (t * aufteilung.trainingstagKalorien + (7 - t) * aufteilung.ruhetagKalorien) / 7.0
            assertEquals("t=$t", z.kalorien.toDouble(), schnitt, 1.0)
            assertEquals(CalorieCalculator.TAGESUNTERSCHIED_KCAL.toDouble(), (aufteilung.trainingstagKalorien - aufteilung.ruhetagKalorien).toDouble(), 1.0)
        }
    }

    @Test
    fun `Protein und Fett bleiben, Kohlenhydrate tragen den Unterschied`() {
        val z = ziel(4)
        val a = z.tagesaufteilung!!
        assertTrue(a.trainingstagKohlenhydrate > a.ruhetagKohlenhydrate)
        // 150 kcal ≈ 37,5 g Kohlenhydrate
        assertEquals(37.5, (a.trainingstagKohlenhydrate - a.ruhetagKohlenhydrate).toDouble(), 1.5)
    }

    @Test
    fun `ohne Angabe oder bei null und sieben Trainingstagen keine Aufteilung`() {
        assertNull(ziel(null).tagesaufteilung)
        assertNull(ziel(0).tagesaufteilung)
        assertNull(ziel(7).tagesaufteilung)
    }

    @Test
    fun `der Ruhetag faellt nie unter den Grundumsatz`() {
        assertNull(CalorieCalculator.tagesaufteilung(1800.0, 150.0, 70.0, grundumsatz = 1790.0, trainingstageProWoche = 4))
        assertNotNull(CalorieCalculator.tagesaufteilung(2400.0, 150.0, 70.0, grundumsatz = 1790.0, trainingstageProWoche = 4))
    }

    @Test
    fun `Tagesziel fuer heute waehlt Trainings- oder Ruhetag, sonst den Durchschnitt`() {
        val z = ziel(4)
        val a = z.tagesaufteilung!!
        assertEquals(a.trainingstagKalorien, z.kalorienFuer(true))
        assertEquals(a.ruhetagKalorien, z.kalorienFuer(false))
        assertEquals(z.kalorien, z.kalorienFuer(null))
        assertEquals(ziel(null).kalorien, ziel(null).kalorienFuer(true))
    }

    @Test
    fun `Trainingstage kommen zuerst aus dem Profil, dann aus den Plan-Wochentagen, Rotation zaehlt nicht`() {
        val plaene = listOf(
            TrainingPlan(id = 1, name = "A", wochentage = setOf(Weekday.MONTAG, Weekday.DONNERSTAG)),
            TrainingPlan(id = 2, name = "B", wochentage = setOf(Weekday.DONNERSTAG)),
            TrainingPlan(id = 3, name = "C", inRotation = true),
        )
        assertEquals(4, Trainingstage.proWoche(TrainingProfile(einheitenProWoche = 4), plaene))
        assertEquals(2, Trainingstage.proWoche(TrainingProfile(), plaene))
        assertNull(Trainingstage.proWoche(TrainingProfile(), listOf(TrainingPlan(id = 3, name = "C", inRotation = true))))
    }

    @Test
    fun `heute Trainingstag - Plan, abgeschlossene Einheit oder unbekannt`() {
        val montag = listOf(TrainingPlan(id = 1, name = "A", wochentage = setOf(Weekday.MONTAG)))
        val nurRotation = listOf(TrainingPlan(id = 2, name = "B", inRotation = true))
        assertEquals(true, Trainingstage.heuteIstTrainingstag(Weekday.MONTAG, montag, heuteTrainiert = false))
        assertEquals(false, Trainingstage.heuteIstTrainingstag(Weekday.DIENSTAG, montag, heuteTrainiert = false))
        assertEquals(true, Trainingstage.heuteIstTrainingstag(Weekday.DIENSTAG, montag, heuteTrainiert = true))
        assertNull(Trainingstage.heuteIstTrainingstag(Weekday.DIENSTAG, nurRotation, heuteTrainiert = false))
        assertEquals(true, Trainingstage.heuteIstTrainingstag(Weekday.DIENSTAG, nurRotation, heuteTrainiert = true))
    }
}
