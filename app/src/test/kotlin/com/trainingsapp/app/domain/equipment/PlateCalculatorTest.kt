package com.trainingsapp.app.domain.equipment

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun `Katalog-Uebungen zaehlen ueber ihr Geraet statt ueber den Namen`() {
        fun katalog(id: String, geraet: Geraet?) =
            PlateCalculator.istLanghantelUebung(id.replace('_', ' '), ExerciseCategory.FREIHANTEL, geraet, id)
        assertTrue(katalog("Barbell_Squat", Geraet.LANGHANTEL))
        assertTrue(katalog("Sumo_Deadlift", Geraet.LANGHANTEL))
        assertFalse(katalog("EZ-Bar_Curl", Geraet.LANGHANTEL))
        assertFalse(katalog("Dumbbell_Bench_Press", Geraet.KURZHANTEL))
    }

    @Test
    fun `Scheibenrechner nur bei Langhantel-Uebungen`() {
        assertTrue(PlateCalculator.istLanghantelUebung("Bankdrücken (Langhantel)", ExerciseCategory.FREIHANTEL))
        assertTrue(PlateCalculator.istLanghantelUebung("Kreuzheben", ExerciseCategory.FREIHANTEL))
        assertTrue(PlateCalculator.istLanghantelUebung("Langhantelrudern", ExerciseCategory.FREIHANTEL))
        assertFalse(PlateCalculator.istLanghantelUebung("Schulterdrücken (Kurzhantel)", ExerciseCategory.FREIHANTEL))
        assertFalse(PlateCalculator.istLanghantelUebung("Seitheben", ExerciseCategory.FREIHANTEL))
        assertFalse(PlateCalculator.istLanghantelUebung("Beinpresse", ExerciseCategory.MASCHINE))
    }

    @Test
    fun `100 kg auf 20 kg Stange ergibt 1x25 und 1x15 pro Seite`() {
        val load = PlateCalculator.berechne(100.0)!!
        assertEquals(listOf(25.0, 15.0), load.scheibenProSeite)
        assertEquals("1×25 · 1×15", load.scheibenText())
        assertEquals(100.0, load.erreichtesGewichtKg, 0.0)
        assertFalse(load.weichtVomZielAb(100.0))
    }

    @Test
    fun `gleiche Scheiben werden zusammengefasst`() {
        val load = PlateCalculator.berechne(110.0)!!
        assertEquals("1×25 · 1×20", load.scheibenText())
        val doppelt = PlateCalculator.berechne(120.0)!!
        assertEquals("2×25", doppelt.scheibenText())
    }

    @Test
    fun `halbe Kilo werden mit Dezimalkomma angezeigt`() {
        val load = PlateCalculator.berechne(62.5)!!
        assertEquals("1×20 · 1×1,25", load.scheibenText())
    }

    @Test
    fun `nicht ladbarer Rest wird abgerundet und als Abweichung erkannt`() {
        val load = PlateCalculator.berechne(21.0)!!
        assertTrue(load.scheibenProSeite.isEmpty())
        assertEquals(20.0, load.erreichtesGewichtKg, 0.0)
        assertTrue(load.weichtVomZielAb(21.0))
    }

    @Test
    fun `Ziel unter Stangengewicht liefert null`() {
        assertNull(PlateCalculator.berechne(15.0))
    }

    @Test
    fun `eigenes Stangengewicht wird beruecksichtigt`() {
        val load = PlateCalculator.berechne(35.0, stangenGewichtKg = 15.0)!!
        assertEquals(listOf(10.0), load.scheibenProSeite)
    }
}
