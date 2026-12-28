package com.trainingsapp.app.core.designsystem.component

import android.content.res.AssetManager
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Kantenlänge der Zeichenfläche, für die die Pfade erstellt sind. */
private const val FLAECHE = 512f
private const val BILD_MILLIS = 700L

/**
 * Die mitgelieferten Übungszeichnungen (CC BY-SA 4.0, siehe Quellen). Schlüssel ist die Katalog-ID oder,
 * bei Standardübungen, der Name. Erzeugt von tools/bilder/build_bilder.py.
 */
object UebungsBilder {
    private var zuordnung: Map<String, String>? = null
    private val geladen = LruCache<String, List<Path>>(40)

    /** Die Einzelbilder einer Übung; `null`, wenn es keine Zeichnung gibt. Liest Dateien — nicht im UI-Thread aufrufen. */
    @Synchronized
    fun lade(assets: AssetManager, name: String, katalogId: String?): List<Path>? {
        val karte = zuordnung ?: Json.decodeFromString<Map<String, String>>(
            assets.open("uebungsbilder/zuordnung.json").bufferedReader().use { it.readText() },
        ).also { zuordnung = it }
        val datei = karte[katalogId] ?: karte[name] ?: return null
        return geladen.get(datei) ?: assets.open("uebungsbilder/$datei.txt").bufferedReader().useLines { zeilen ->
            zeilen.map { zeile ->
                PathParser().parsePathString(zeile).toPath().apply { fillType = PathFillType.EvenOdd }
            }.toList()
        }.also { geladen.put(datei, it) }
    }
}

/**
 * Zeichnung einer Übung in der Textfarbe des Designs. [animiert] spielt die Bewegung ab (nur, wenn
 * Animationen eingeschaltet sind). Ohne Zeichnung erscheint [ersatz].
 */
@Composable
fun UebungsBild(
    name: String,
    katalogId: String?,
    modifier: Modifier = Modifier,
    animiert: Boolean = false,
    beschreibung: String? = null,
    ersatz: @Composable () -> Unit = {},
) {
    val assets = LocalContext.current.assets
    val bilder by produceState<List<Path>?>(null, name, katalogId) {
        value = withContext(Dispatchers.IO) { UebungsBilder.lade(assets, name, katalogId) }
    }
    val pfade = bilder ?: return ersatz()

    val bewegt = animiert && rememberAnimationenAktiv()
    var schritt by remember(pfade) { mutableIntStateOf(0) }
    LaunchedEffect(pfade, bewegt) {
        while (bewegt) {
            delay(BILD_MILLIS)
            schritt++
        }
    }
    // Hin und wieder zurück (0, 1, 2, 1, …), damit die Bewegung nicht springt.
    val runde = (2 * pfade.size - 2).coerceAtLeast(1)
    val bild = (schritt % runde).let { if (it < pfade.size) it else runde - it }

    val farbe = MaterialTheme.colorScheme.onSurface
    val vorgelesen = if (beschreibung == null) Modifier else Modifier.semantics { contentDescription = beschreibung }
    Canvas(modifier.aspectRatio(1f).then(vorgelesen)) {
        scale(size.minDimension / FLAECHE, pivot = Offset.Zero) { drawPath(pfade[bild], farbe) }
    }
}
