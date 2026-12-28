package com.trainingsapp.app.domain.equipment

import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrtRegelnTest {

    private fun uebung(id: Long, name: String, gruppe: MuscleGroup, untergruppe: String? = null, geraet: Geraet?, zeit: Boolean = false, archiviert: Boolean = false) =
        Exercise(id = id, name = name, muskelgruppe = gruppe, untergruppe = untergruppe, kategorie = ExerciseCategory.FREIHANTEL, geraet = geraet, istZeitbasiert = zeit, istArchiviert = archiviert)

    private val zuhause = Location(1, "Zuhause", setOf(Geraet.KURZHANTEL, Geraet.BAND))
    private val studio = Location(2, "Studio", setOf(Geraet.LANGHANTEL, Geraet.KURZHANTEL, Geraet.MASCHINE, Geraet.KABELZUG))

    @Test
    fun `Geraet aus Name und Kategorie`() {
        assertEquals(Geraet.LANGHANTEL, GeraetAbleitung.ableiten("Bankdrücken (Langhantel)", ExerciseCategory.FREIHANTEL))
        assertEquals(Geraet.KURZHANTEL, GeraetAbleitung.ableiten("Schulterdrücken (Kurzhantel)", ExerciseCategory.FREIHANTEL))
        assertEquals(Geraet.LANGHANTEL, GeraetAbleitung.ableiten("Kreuzheben", ExerciseCategory.FREIHANTEL))
        assertEquals(Geraet.KURZHANTEL, GeraetAbleitung.ableiten("Seitheben", ExerciseCategory.FREIHANTEL))
        assertEquals(Geraet.KABELZUG, GeraetAbleitung.ableiten("Face Pulls", ExerciseCategory.KABELZUG))
        assertEquals(Geraet.MASCHINE, GeraetAbleitung.ableiten("Beinpresse", ExerciseCategory.MASCHINE))
        assertEquals(Geraet.KOERPERGEWICHT, GeraetAbleitung.ableiten("Liegestütze", ExerciseCategory.EIGENGEWICHT))
        assertNull(GeraetAbleitung.ableiten("Meine Spezialübung", ExerciseCategory.FREIHANTEL))
    }

    @Test
    fun `jede Katalog-Uebung bekommt ein Geraet`() {
        val ohne = SeedData.exercises.filter { it.geraet == null }.map { it.name }
        assertTrue("ohne Gerät: $ohne", ohne.isEmpty())
    }

    @Test
    fun `Ort bestimmt die Ausruestungsstufe fuer Planvorschlaege`() {
        assertEquals(Ausruestung.STUDIO, OrtRegeln.ausruestung(studio))
        assertEquals(Ausruestung.HANTELN_ZUHAUSE, OrtRegeln.ausruestung(zuhause))
        assertEquals(Ausruestung.EIGENGEWICHT, OrtRegeln.ausruestung(Location(3, "Park", setOf(Geraet.BAND))))
        assertEquals(Ausruestung.HANTELN_ZUHAUSE, OrtRegeln.ausruestung(Location(4, "Garage", setOf(Geraet.LANGHANTEL))))
    }

    @Test
    fun `am Ort machbar - unbekanntes Geraet und Koerpergewicht gehen immer`() {
        assertTrue(zuhause.erlaubt(uebung(1, "Curls", MuscleGroup.ARME, geraet = Geraet.KURZHANTEL)))
        assertFalse(zuhause.erlaubt(uebung(2, "Bankdrücken", MuscleGroup.BRUST, geraet = Geraet.LANGHANTEL)))
        assertTrue(zuhause.erlaubt(uebung(3, "Liegestütze", MuscleGroup.BRUST, geraet = Geraet.KOERPERGEWICHT)))
        assertTrue(zuhause.erlaubt(uebung(4, "Eigene", MuscleGroup.BRUST, geraet = null)))
    }

    @Test
    fun `Alternativen - gleiche Gruppe, am Ort machbar, Untergruppe zuerst, nicht die Ausgangsuebung`() {
        val aktuell = uebung(1, "Bankdrücken (Langhantel)", MuscleGroup.BRUST, "Mittlere Brust", Geraet.LANGHANTEL)
        val alle = listOf(
            aktuell,
            uebung(2, "Bankdrücken (Kurzhantel)", MuscleGroup.BRUST, "Mittlere Brust", Geraet.KURZHANTEL),
            uebung(3, "Fliegende", MuscleGroup.BRUST, "Obere Brust", Geraet.KURZHANTEL),
            uebung(4, "Butterfly", MuscleGroup.BRUST, "Mittlere Brust", Geraet.MASCHINE),
            uebung(5, "Liegestütze", MuscleGroup.BRUST, "Mittlere Brust", Geraet.KOERPERGEWICHT),
            uebung(6, "Langhantel-Schrägbank", MuscleGroup.BRUST, "Obere Brust", Geraet.LANGHANTEL),
            uebung(7, "Kniebeuge", MuscleGroup.BEINE, geraet = Geraet.LANGHANTEL),
            uebung(8, "Alte Brustübung", MuscleGroup.BRUST, "Mittlere Brust", Geraet.KURZHANTEL, archiviert = true),
            uebung(9, "Plank", MuscleGroup.BRUST, geraet = Geraet.KOERPERGEWICHT, zeit = true),
        )
        val zuhauseAlternativen = OrtRegeln.alternativen(aktuell, alle, zuhause).map { it.name }
        // Mittlere Brust zuerst; Kurzhantel/Körpergewicht gehen zuhause, Butterfly (Maschine) und Langhantel nicht
        assertEquals(listOf("Bankdrücken (Kurzhantel)", "Liegestütze", "Fliegende"), zuhauseAlternativen)
        assertFalse("Bankdrücken (Langhantel)" in zuhauseAlternativen)

        val ohneOrt = OrtRegeln.alternativen(aktuell, alle, null).map { it.name }
        assertTrue("Butterfly" in ohneOrt)
        assertFalse("Alte Brustübung" in ohneOrt)
        assertFalse("Plank" in ohneOrt)
        assertFalse("Kniebeuge" in ohneOrt)
    }
}
