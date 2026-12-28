package com.trainingsapp.app.core.designsystem.component

import android.content.res.AssetManager
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.MuscleGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BREITE = 727f
private const val HOEHE = 1280f
private const val OBEN = 95f

private class Ansicht(val links: Float, val flaechen: List<Flaeche>)

/** [gruppe] ist `null` für Kopf, Hände und Füße. [region] dient dem Treffertest beim Antippen. */
private class Flaeche(val gruppe: MuscleGroup?, val pfad: Path, val region: Region)

/** Umrisse aus assets/koerper.txt (MuscleMap, MIT): Vorder- und Rückansicht. */
private object Koerper {
    private var ansichten: List<Ansicht>? = null

    @Synchronized
    fun lade(assets: AssetManager): List<Ansicht> = ansichten ?: run {
        val zeilen = assets.open("koerper.txt").bufferedReader().use { it.readLines() }.map { it.split('|') }
        val ganzeFlaeche = Region(0, 0, 2000, 2000)
        listOf("v" to 0f, "h" to 718f).map { (kennung, links) ->
            Ansicht(
                links,
                zeilen.filter { it[0] == kennung }.map { (_, gruppe, daten) ->
                    val pfad = PathParser().parsePathString(daten).toPath()
                    Flaeche(
                        MuscleGroup.entries.firstOrNull { it.name == gruppe },
                        pfad,
                        Region().apply { setPath(pfad.asAndroidPath(), ganzeFlaeche) },
                    )
                },
            )
        }
    }.also { ansichten = it }
}

/**
 * Körper von vorne und hinten, je Muskelgruppe eingefärbt. Antippen meldet die Gruppe. Für Vorlesefunktionen
 * braucht der Aufrufer zusätzlich eine Liste mit denselben Gruppen.
 */
@Composable
fun KoerperKarte(
    farben: Map<MuscleGroup, Color>,
    ohneGruppe: Color,
    onTippen: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier,
    /** Farbe für Gruppen, die in [farben] fehlen. */
    ungenutzt: Color = ohneGruppe,
) {
    val assets = LocalContext.current.assets
    val ansichten by produceState(emptyList<Ansicht>()) { value = withContext(Dispatchers.IO) { Koerper.lade(assets) } }
    val beschreibung = tr("Körperkarte, Vorder- und Rückseite", "Body map, front and back")
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = beschreibung },
        horizontalArrangement = Arrangement.Center,
    ) {
        ansichten.forEach { ansicht ->
            Canvas(
                Modifier
                    .weight(1f)
                    .aspectRatio(BREITE / HOEHE)
                    .pointerInput(ansicht, onTippen) {
                        detectTapGestures { punkt ->
                            val massstab = size.width / BREITE
                            val x = (punkt.x / massstab + ansicht.links).toInt()
                            val y = (punkt.y / massstab + OBEN).toInt()
                            ansicht.flaechen.firstOrNull { it.gruppe != null && it.region.contains(x, y) }
                                ?.gruppe?.let(onTippen)
                        }
                    },
            ) {
                val massstab = size.width / BREITE
                scale(massstab, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    translate(-ansicht.links, -OBEN) {
                        ansicht.flaechen.forEach { drawPath(it.pfad, farben[it.gruppe] ?: if (it.gruppe == null) ohneGruppe else ungenutzt) }
                    }
                }
            }
        }
    }
}
