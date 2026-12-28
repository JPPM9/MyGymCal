package com.trainingsapp.app.data.katalog

import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.domain.nutrition.KatalogLebensmittel
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Prüft die mitgelieferte Gerichte-Datei: lesbar, eindeutig und mit plausiblen Nährwerten je Portion. */
class GerichteKatalogTest {
    private val gerichte: List<KatalogLebensmittel> = Json { ignoreUnknownKeys = true }.decodeFromString(
        File("src/main/assets/lebensmittel_gerichte.json").readText(),
    )

    private fun kcalJePortion(g: KatalogLebensmittel) = g.kcal * (g.portionGramm ?: 0.0) / 100.0

    @Test fun vieleGerichteMitQuelleGericht() {
        assertTrue("nur ${gerichte.size} Gerichte", gerichte.size >= 400)
        assertTrue(gerichte.all { it.quelle == LebensmittelQuelle.GERICHT })
    }

    @Test fun namenUndIdsSindEindeutig() {
        assertEquals(gerichte.size, gerichte.map { it.name.lowercase() }.toSet().size)
        assertEquals(gerichte.size, gerichte.map { it.id }.toSet().size)
    }

    @Test fun jedesGerichtHatPortionUndPlausibleWerte() {
        gerichte.forEach { g ->
            assertTrue("${g.name}: keine Portion", g.portionName != null && (g.portionGramm ?: 0.0) > 0)
            // Vom Schokoriegel bis zum Quiche-Stück: 100 bis 1.100 kcal je Portion.
            assertTrue("${g.name}: ${kcalJePortion(g)} kcal", kcalJePortion(g) in 100.0..1100.0)
            // Energie muss zu den Makros passen (4/4/9 kcal je g), Ballaststoffe und Alkohol lassen etwas Spielraum.
            val ausMakros = g.protein * 4 + g.kh * 4 + g.fett * 9
            assertTrue("${g.name}: ${g.kcal} kcal gegen $ausMakros aus Makros", g.kcal in ausMakros * 0.8..ausMakros * 1.2 + 15)
        }
    }
}
