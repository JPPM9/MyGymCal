package com.trainingsapp.app.ui.feature.bodymetrics

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.toGermanDateShort
import java.time.LocalDate

/**
 * Einfacher, selbstgebauter Linienchart für eine einzelne Zeitreihe (z. B. Gewicht über
 * die Zeit). Bewusst ohne Chart-Bibliothek — deckt den aktuellen Bedarf (eine Serie,
 * wenige Dutzend bis niedrige Hunderte Punkte) vollständig ab; siehe Plan-Begründung.
 */
@Composable
fun WeightTrendChart(
    points: List<Pair<LocalDate, Double>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val sorted = remember(points) { points.sortedBy { it.first } }

    if (sorted.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                tr("Mindestens 2 Einträge nötig, um einen Verlauf zu zeichnen.", "At least 2 entries are needed to draw a trend."),
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
            )
        }
        return
    }

    val minValue = sorted.minOf { it.second }
    val maxValue = sorted.maxOf { it.second }

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("%.1f".format(maxValue), style = MaterialTheme.typography.labelSmall, color = textColor)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val valueRange = (maxValue - minValue).takeIf { it > 0.0 } ?: 1.0
            val stepX = if (sorted.size > 1) size.width / (sorted.size - 1) else 0f

            fun offsetFor(index: Int): Offset {
                val value = sorted[index].second
                val x = index * stepX
                val normalized = (value - minValue) / valueRange
                val y = size.height - (normalized * size.height).toFloat()
                return Offset(x, y)
            }

            for (index in 0 until sorted.size - 1) {
                drawLine(
                    color = lineColor,
                    start = offsetFor(index),
                    end = offsetFor(index + 1),
                    strokeWidth = 5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
            sorted.indices.forEach { index ->
                drawCircle(color = lineColor, radius = 6f, center = offsetFor(index))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(sorted.first().first.toGermanDateShort(), style = MaterialTheme.typography.labelSmall, color = textColor)
            Text("%.1f".format(minValue), style = MaterialTheme.typography.labelSmall, color = textColor)
            Text(sorted.last().first.toGermanDateShort(), style = MaterialTheme.typography.labelSmall, color = textColor)
        }
    }
}
