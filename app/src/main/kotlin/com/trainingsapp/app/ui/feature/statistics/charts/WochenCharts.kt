package com.trainingsapp.app.ui.feature.statistics.charts

import com.trainingsapp.app.core.common.tr
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import kotlin.math.floor
import kotlin.math.ceil
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisTickComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.patrykandpatrick.vico.compose.cartesian.data.lineSeries
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.toGermanDateShort
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.domain.statistics.WochenWert
import androidx.compose.material3.Text

private const val CHART_HOEHE_DP = 220

/**
 * Wochen-Balkendiagramm — für Trainingshäufigkeit, Gesamtvolumen, Trainingszeit und Kalorien.
 * Bei vielen Säulen ist das Diagramm scrollbar und beginnt **rechts**, bei den neuesten Werten; mit [alleSichtbar]
 * passt stattdessen alles ohne Scrollen in die Breite (für kurze Reihen wie die letzten 14 Tage).
 * [zweiteReihe] (gleich lang wie [daten]) steht als zweite, neutral graue Säule je Tag daneben — z. B. Verbrauch neben Gegessen.
 */
@Composable
fun WochenBalkenChart(
    daten: List<WochenWert>,
    modifier: Modifier = Modifier,
    alleSichtbar: Boolean = false,
    zweiteReihe: List<WochenWert>? = null,
) {
    if (daten.isEmpty() || daten.all { it.wert == 0.0 }) {
        LeererChartHinweis(modifier)
        return
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(daten, zweiteReihe) {
        modelProducer.runTransaction {
            extras { it[DATEN_BESCHRIFTUNG] = daten.beschriftung() }
            columnSeries {
                series(daten.map { it.wert })
                zweiteReihe?.let { series(it.map { w -> w.wert }) }
            }
        }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(
                columnProvider = if (zweiteReihe == null) {
                    ColumnCartesianLayer.ColumnProvider.series(
                        rememberLineComponent(Fill(MaterialTheme.colorScheme.primary), 12.dp),
                    )
                } else {
                    ColumnCartesianLayer.ColumnProvider.series(
                        rememberLineComponent(Fill(MaterialTheme.colorScheme.primary), 8.dp),
                        rememberLineComponent(Fill(MaterialTheme.colorScheme.outline), 8.dp),
                    )
                },
            ),
            startAxis = chartVerticalAxis(),
            bottomAxis = chartHorizontalAxis(WochenBeschriftung),
        ),
        modelProducer = modelProducer,
        modifier = modifier
            .fillMaxWidth()
            .height(CHART_HOEHE_DP.dp)
            .semantics { contentDescription = chartBeschreibung(daten) },
        scrollState = rememberVicoScrollState(scrollEnabled = !alleSichtbar, initialScroll = Scroll.Absolute.End),
        zoomState = if (alleSichtbar) {
            rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content)
        } else {
            rememberVicoZoomState()
        },
    )
}

/** Wochen-Liniendiagramm — für die Entwicklung einer einzelnen Übung über die Zeit. */
@Composable
fun WochenLinienChart(daten: List<WochenWert>, modifier: Modifier = Modifier, abNull: Boolean = true) {
    if (daten.isEmpty() || daten.all { it.wert == 0.0 }) {
        LeererChartHinweis(modifier)
        return
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(daten) {
        modelProducer.runTransaction {
            extras { it[DATEN_BESCHRIFTUNG] = daten.beschriftung() }
            lineSeries { series(daten.map { it.wert }) }
        }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                rangeProvider = if (abNull) remember { CartesianLayerRangeProvider.auto() } else DatenBereich,
                lineProvider = LineCartesianLayer.LineProvider.series(
                    LineCartesianLayer.rememberLine(
                        LineCartesianLayer.LineFill.single(Fill(MaterialTheme.colorScheme.primary)),
                    ),
                ),
            ),
            startAxis = chartVerticalAxis(),
            bottomAxis = chartHorizontalAxis(WochenBeschriftung),
        ),
        modelProducer = modelProducer,
        modifier = modifier
            .fillMaxWidth()
            .height(CHART_HOEHE_DP.dp)
            .semantics { contentDescription = chartBeschreibung(daten) },
    )
}

/**
 * Y-Achse um die Werte herum statt ab 0 — bei Gewichtsverläufen (z. B. 85 → 95 kg) wäre der
 * Fortschritt sonst kaum sichtbar. Auf 5er-Schritte gerundet, mit etwas Luft.
 */
private object DatenBereich : CartesianLayerRangeProvider {
    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore): Double =
        (floor((minY - 2.5) / 5.0) * 5.0).coerceAtLeast(0.0)

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore): Double =
        ceil((maxY + 2.5) / 5.0) * 5.0
}

@Composable
private fun chartVerticalAxis() = VerticalAxis.rememberStart(
    line = rememberAxisLineComponent(fill = Fill(MaterialTheme.colorScheme.outlineVariant)),
    label = rememberAxisLabelComponent(style = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)),
    tick = rememberAxisTickComponent(fill = Fill(MaterialTheme.colorScheme.outlineVariant)),
    guideline = rememberLineComponent(Fill(MaterialTheme.colorScheme.outlineVariant), 1.dp),
    // Chartstil: genau zwei Linien/Beschriftungen — obere Skalengrenze und Basislinie.
    itemPlacer = remember { VerticalAxis.ItemPlacer.count({ 2 }) },
)

@Composable
private fun chartHorizontalAxis(formatter: CartesianValueFormatter) = HorizontalAxis.rememberBottom(
    line = rememberAxisLineComponent(fill = Fill(MaterialTheme.colorScheme.outlineVariant)),
    label = rememberAxisLabelComponent(style = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)),
    tick = rememberAxisTickComponent(fill = Fill(MaterialTheme.colorScheme.outlineVariant)),
    guideline = null,
    valueFormatter = formatter,
)

/** Textfassung des Diagramms für Screenreader: Anzahl, höchster und neuester Wert (die Einheit steht im Titel der Karte). */
internal fun chartBeschreibung(daten: List<WochenWert>): String {
    val hoechster = daten.maxBy { it.wert }
    val neuester = daten.last()
    return tr("Diagramm mit ${daten.size} Werten. Höchster Wert ${hoechster.wert.formatKg()} am ${hoechster.wochenStart.toGermanDateShort()}. ", "Chart with ${daten.size} values. Highest value ${hoechster.wert.formatKg()} on ${hoechster.wochenStart.toGermanDateShort()}. ") +
        tr("Neuester Wert ${neuester.wert.formatKg()} am ${neuester.wochenStart.toGermanDateShort()}.", "Latest value ${neuester.wert.formatKg()} on ${neuester.wochenStart.toGermanDateShort()}.")
}

private val DATEN_BESCHRIFTUNG = ExtraStore.Key<List<String>>()

private fun List<WochenWert>.beschriftung() = map { it.wochenStart.toGermanDateShort() }

/**
 * Die Daten an der Achse reisen im Modell mit: Das neue Modell entsteht erst im Hintergrund, bis dahin zeichnet Vico noch
 * das alte. Leere Texte lässt Vico nicht zu (Absturz), daher der Strich als Rückfall.
 */
private val WochenBeschriftung = CartesianValueFormatter { context, x, _ ->
    context.model.extraStore.getOrNull(DATEN_BESCHRIFTUNG)?.getOrNull(x.toInt()) ?: "–"
}

/** Leerer Zeitraum: Skala bleibt sichtbar, beide Grenzen zeigen „0“ — nichts wird frei erfunden. */
@Composable
private fun LeererChartHinweis(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier.fillMaxWidth().height(CHART_HOEHE_DP.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            LeereSkalenzeile(colors.onSurfaceVariant, colors.outlineVariant)
            LeereSkalenzeile(colors.onSurfaceVariant, colors.outlineVariant)
        }
        Text(
            tr("Keine Daten in diesem Zeitraum", "No data in this period"),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun LeereSkalenzeile(textFarbe: androidx.compose.ui.graphics.Color, linienFarbe: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("0", color = textFarbe, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
        Box(Modifier.weight(1f).height(1.dp).background(linienFarbe))
    }
}
