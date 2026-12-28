package com.trainingsapp.app.ui.feature.quellen

import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppTopBar

private data class Quelle(val titel: String, val text: String)

/** Datenquellen, die in der App stecken — mit Namensnennung und Lizenz. Wächst mit jeder neuen Quelle. */
private val QUELLEN = listOf(
    Quelle(
        tr("Übungskatalog", "Exercise catalogue"),
        tr("„free-exercise-db“ von yuhonas (github.com/yuhonas/free-exercise-db). Lizenz: Unlicense, gemeinfrei. ", "“free-exercise-db” by yuhonas (github.com/yuhonas/free-exercise-db). Licence: Unlicense, public domain. ") +
            tr("Übernommen wurden nur Texte (Name, Muskel, Gerät, Anleitung), keine Bilder. Gekürzt und umsortiert.", "Only texts were used (name, muscle, equipment, instructions), no images. Shortened and reordered."),
    ),
    Quelle(
        tr("Lebensmittel und Nährwerte", "Foods and nutrition values"),
        "Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0. Karlsruhe. " +
            tr("https://doi.org/10.25826/Data20251217-134202-0 — kostenfrei und ohne Lizenzbarrieren bereitgestellt, ", "https://doi.org/10.25826/Data20251217-134202-0 — provided free of charge and without licence barriers, ") +
            tr("ausdrücklich auch für App-Entwicklung nutzbar. Übernommen wurden Name, Energie, Protein, Fett, ", "explicitly also for app development. Used: name, energy, protein, fat, ") +
            tr("verfügbare Kohlenhydrate, Ballaststoffe und Zucker je 100 g; Einträge ohne vollständige Hauptnährwerte fehlen.", "available carbohydrates, fibre and sugar per 100 g; entries without complete main values are left out."),
    ),
    Quelle(
        tr("Schweizer Lebensmittel", "Swiss foods"),
        "Bundesamt für Lebensmittelsicherheit und Veterinärwesen BLV: Schweizer Nährwertdatenbank, Version 7.1, " +
            tr("naehrwertdaten.ch. Laut Downloadseite kostenlos und mit Quellenvermerk auch für Ernährungstagebuch-Apps ", "naehrwertdaten.ch. According to the download page free of charge and, with attribution, also usable for food diary ") +
            tr("nutzbar. Übernommen wurden Name, Energie, Protein, Fett, verfügbare Kohlenhydrate, Ballaststoffe und Zucker ", "apps. Used: name, energy, protein, fat, available carbohydrates, fibre and sugar ") +
            tr("je 100 g; Einträge, die es unter gleichem Namen schon im Bundeslebensmittelschlüssel gibt, fehlen.", "per 100 g; entries with the same name in the German database are left out."),
    ),
    Quelle(
        tr("Gerichte", "Dishes"),
        tr("Rund 480 Gerichte wie Kartoffelpfanne mit Hähnchen oder Spaghetti Carbonara. Die Rezepte (Zutaten und Mengen für eine ", "About 480 dishes such as Kartoffelpfanne mit Hähnchen or Spaghetti Carbonara. The recipes (ingredients and amounts for one ") +
            tr("Portion) sind eigene Zusammenstellungen; die Nährwerte sind aus den Werten der Zutaten im Bundeslebensmittelschlüssel ", "portion) are our own; the nutrition values are calculated from the ingredients in the German food database. ") +
            tr("berechnet. Das sind Richtwerte: Zutaten, Menge und Zubereitung (zum Beispiel Öl) weichen bei dir ab. ", "These are guidelines: ingredients, amounts and preparation (oil, for example) will differ for you. ") +
            tr("Für genaue Werte lege das Gericht als eigenes Lebensmittel an.", "For exact values, create the dish as a custom food."),
    ),
    Quelle(
        tr("Markenprodukte", "Branded products"),
        tr("Open Food Facts (world.openfoodfacts.org): Auszug der 10.000 meistgescannten Produkte aus Deutschland mit ", "Open Food Facts (world.openfoodfacts.org): extract of the 10,000 most scanned products from Germany with ") +
            tr("Name, Marke, Nährwerten je 100 g bzw. 100 ml und Portionsgröße. Die Datenbank steht unter der Open Database ", "name, brand, nutrition values per 100 g or 100 ml and portion size. The database is under the Open Database ") +
            tr("License (ODbL), die Inhalte unter der Database Contents License. Der Auszug ist eine abgeleitete Datenbank ", "License (ODbL), the contents under the Database Contents License. The extract is a derived database ") +
            tr("und steht ebenfalls unter der ODbL (Hinweis und Volltext unten). Die Angaben stammen von ", "and is also under the ODbL (notice and full text below). The data comes from ") +
            tr("Mitwirkenden und können Fehler enthalten — bei Allergien immer die Packung prüfen.", "contributors and may contain errors. If you have allergies, always check the packaging."),
    ),
    Quelle(
        tr("Fotos", "Photos"),
        tr("Aus dem WordPress Photo Directory (wordpress.org/photos), CC0, zugeschnitten. Von Sakin Shrestha, CHiSA, diaz827 und ", "From the WordPress Photo Directory (wordpress.org/photos), CC0, cropped. By Sakin Shrestha, CHiSA, diaz827 and ") +
            tr("Uttkrista Chhetri (in Schwarz-Weiß).", "Uttkrista Chhetri (in black and white)."),
    ),
    Quelle(
        tr("Schrift", "Font"),
        tr("Barlow von The Barlow Project Authors (github.com/jpt/barlow), SIL Open Font License 1.1 — Lizenztext unten.", "Barlow by The Barlow Project Authors (github.com/jpt/barlow), SIL Open Font License 1.1. Licence text below."),
    ),
    Quelle(
        tr("Übungszeichnungen", "Exercise drawings"),
        tr("Von Workout Guide (Bryl Lim), Everkinetic und Open Exercise Art (Alex Mollard), als Pfaddaten aufbereitet von GymMane. ", "By Workout Guide (Bryl Lim), Everkinetic and Open Exercise Art (Alex Mollard), converted to path data by GymMane. ") +
            tr("Lizenz CC BY-SA 4.0 (creativecommons.org/licenses/by-sa/4.0). Ausgewählt und in der Farbe des Designs eingefärbt.", "Licence CC BY-SA 4.0 (creativecommons.org/licenses/by-sa/4.0). Selected and tinted in the colour of the design."),
    ),
    Quelle(
        tr("Körperkarte", "Body map"),
        tr("Umrisse aus MuscleMap von Melih Colpan (github.com/melihcolpan/MuscleMap), MIT-Lizenz — Text unten.", "Outlines from MuscleMap by Melih Colpan (github.com/melihcolpan/MuscleMap), MIT licence. Text below."),
    ),
    Quelle(
        "Software",
        tr("Die App baut auf Open-Source-Bibliotheken unter der Apache License 2.0 auf: AndroidX (Jetpack Compose, Room, ", "The app is built on open source libraries under the Apache License 2.0: AndroidX (Jetpack Compose, Room, ") +
            tr("Material 3, Navigation, Lifecycle, DataStore, Health Connect) und Dagger/Hilt von Google, ", "Material 3, Navigation, Lifecycle, DataStore, Health Connect) and Dagger/Hilt by Google, ") +
            tr("Kotlin, Coroutines und Serialization von JetBrains, Vico von Patryk Goworowski, Reorderable von Calvin Liang, ZXing und ZXing Android Embedded (Barcode-Scanner). ", "Kotlin, Coroutines and Serialization by JetBrains, Vico by Patryk Goworowski, Reorderable by Calvin Liang, ZXing and ZXing Android Embedded (barcode scanner). ") +
            tr("Lizenztext unten.", "Licence text below."),
    ),
)

private val LIZENZTEXTE = listOf(
    tr("Open Food Facts — Hinweis", "Open Food Facts — notice") to "licenses/open-food-facts-HINWEIS.txt",
    "Open Database License (ODbL) 1.0" to "licenses/odbl-1.0.txt",
    "Apache License 2.0" to "licenses/Apache-2.0.txt",
    "SIL Open Font License 1.1 (Barlow)" to "licenses/Barlow-OFL.txt",
    tr("Übungszeichnungen — Hinweis", "Exercise drawings — notice") to "licenses/uebungsbilder-HINWEIS.txt",
    "MIT License (MuscleMap)" to "licenses/MuscleMap-MIT.txt",
)

@Composable
fun QuellenScreen(onNavigateBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AppTopBar(title = tr("Quellen & Lizenzen", "Sources & licences"), onBack = onNavigateBack) },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    tr("Alle Berechnungen und Empfehlungen in der App sind Richtwerte und ersetzen keine medizinische ", "All calculations and recommendations in the app are guidelines and do not replace medical ") +
                        tr("oder trainingswissenschaftliche Beratung.", "or sports science advice."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                QUELLEN.forEach { quelle ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(quelle.titel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(quelle.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                LIZENZTEXTE.forEach { (titel, datei) -> LizenzText(titel, datei) }
            }
        }
    }
}

/** Voller Lizenztext aus den Assets, eingeklappt — er ist lang. */
@Composable
private fun LizenzText(titel: String, datei: String) {
    var offen by rememberSaveable(datei) { mutableStateOf(false) }
    val context = LocalContext.current
    val text = remember(datei, offen) {
        if (!offen) "" else runCatching { context.assets.open(datei).bufferedReader().use { it.readText() }.ohneZeilenumbruchImAbsatz() }
            .getOrDefault(tr("Lizenztext nicht verfügbar.", "Licence text not available."))
    }
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = { offen = !offen }) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                if (offen) tr("Tippen zum Zuklappen", "Tap to collapse") else tr("Tippen für den vollen Lizenztext", "Tap for the full licence text"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (offen) Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Die Lizenztexte sind auf ~80 Zeichen umbrochen; auf dem Handy gäbe das Zeilen-Zickzack — nur Absätze bleiben. */
private fun String.ohneZeilenumbruchImAbsatz() = replace(Regex("[ \\t]*(?<!\\n)\\n(?!\\n)[ \\t]*"), " ")

