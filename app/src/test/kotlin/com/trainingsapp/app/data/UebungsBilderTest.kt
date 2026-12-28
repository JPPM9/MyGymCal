package com.trainingsapp.app.data

import androidx.compose.ui.graphics.vector.PathParser
import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.MuscleGroup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Prüft die erzeugten Dateien aus tools/bilder: eine verwaiste Zuordnung oder ein kaputter Pfad fiele sonst erst beim Ansehen auf. */
class UebungsBilderTest {

    private val assets = File("src/main/assets")
    private val zuordnung = Json.parseToJsonElement(File(assets, "uebungsbilder/zuordnung.json").readText())
        .jsonObject.mapValues { it.value.jsonPrimitive.content }

    @Test
    fun jedeZuordnungGehoertZuEinerUebung() {
        val katalog = Json.parseToJsonElement(File(assets, "katalog.json").readText())
            .jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
        val bekannt = katalog.toSet() + SeedData.exercises.map { it.name }
        assertEquals(emptySet<String>(), zuordnung.keys - bekannt)
    }

    @Test
    fun jedeZeichnungIstVorhandenUndLesbar() {
        zuordnung.values.toSet().forEach { bild ->
            val zeilen = File(assets, "uebungsbilder/$bild.txt").readLines()
            assertTrue(bild, zeilen.isNotEmpty() && zeilen.all { PathParser().parsePathString(it).toNodes().isNotEmpty() })
        }
    }

    @Test
    fun koerperkarteHatJedeGruppeVonVorneOderHinten() {
        val zeilen = File(assets, "koerper.txt").readLines().map { it.split('|') }
        zeilen.forEach { (ansicht, _, pfad) ->
            assertTrue(ansicht == "v" || ansicht == "h")
            assertTrue(PathParser().parsePathString(pfad).toNodes().isNotEmpty())
        }
        assertEquals(
            (MuscleGroup.entries - MuscleGroup.GANZKOERPER).map { it.name }.toSet(),
            zeilen.map { it[1] }.toSet() - "-",
        )
    }
}
