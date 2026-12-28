package com.trainingsapp.app.ui.feature.statistics

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.domain.statistics.KalenderTag
import com.trainingsapp.app.domain.statistics.TrainingsKalender
import com.trainingsapp.app.domain.statistics.TrainingsKalenderRechner
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val ZELLEN_ABSTAND = 3.dp
private val ZEILEN_LABELS = mapOf(0 to tr("Mo", "Mon"), 2 to tr("Mi", "Wed"), 4 to tr("Fr", "Fri"), 6 to tr("So", "Sun"))
private val TAG_FORMAT = DateTimeFormatter.ofPattern(tr("dd.MM.", "d MMM"))

/**
 * Trainingskalender im Stil eines Aktivitäts-Rasters: eine Spalte je Woche (links die älteste), je Zeile
 * ein Wochentag; je dunkler eine Zelle, desto mehr Sätze an dem Tag. Ein Tipp auf einen Tag zeigt seine
 * Sätze. Das Raster selbst ist für TalkBack stumm — die Zusammenfassung darunter trägt die Aussage.
 */
@Composable
fun KalenderHeatmap(kalender: TrainingsKalender, modifier: Modifier = Modifier) {
    var gewaehlt by remember { mutableStateOf<LocalDate?>(null) }
    val heute = LocalDate.now()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(ZELLEN_ABSTAND),
        ) {
            Column(
                modifier = Modifier.width(24.dp),
                verticalArrangement = Arrangement.spacedBy(ZELLEN_ABSTAND),
            ) {
                // Gleich hohe Platzhalter, damit die Beschriftung zu den Zeilen des Rasters passt.
                repeat(7) { zeile ->
                    Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.CenterStart) {
                        ZEILEN_LABELS[zeile]?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            kalender.wochen.forEach { woche ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ZELLEN_ABSTAND),
                ) {
                    woche.forEach { tag ->
                        Zelle(
                            tag = tag,
                            istHeute = tag.datum == heute,
                            gewaehlt = tag.datum == gewaehlt,
                            onClick = { gewaehlt = if (gewaehlt == tag.datum) null else tag.datum },
                        )
                    }
                }
            }
        }

        val auswahl = gewaehlt?.let { datum -> kalender.wochen.flatten().firstOrNull { it.datum == datum } }
        Text(
            text = auswahl?.let { tagText(it) } ?: zusammenfassung(kalender),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { Legende() }
    }
}

@Composable
private fun Zelle(tag: KalenderTag, istHeute: Boolean, gewaehlt: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val form = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .then(
                when {
                    tag.inZukunft -> Modifier
                    // Leere Tage: Ring statt Fläche (outline, mindestens 3:1), Trainingstage gefüllt in primary.
                    tag.stufe == 0 -> Modifier.clickable(onClick = onClick)
                    else -> Modifier.background(stufenFarbe(tag.stufe), form).clickable(onClick = onClick)
                },
            )
            .then(
                when {
                    gewaehlt -> Modifier.border(2.dp, colors.onSurface, form)
                    !tag.inZukunft && tag.stufe == 0 -> Modifier.border(Dimens.DotRing, colors.outline, form)
                    istHeute -> Modifier.border(1.dp, colors.onSurfaceVariant, form)
                    else -> Modifier
                },
            ),
    )
}

@Composable
private fun Legende() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZELLEN_ABSTAND)) {
        Text(tr("weniger", "less"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        (0..TrainingsKalenderRechner.STUFEN).forEach { stufe ->
            val klein = RoundedCornerShape(2.dp)
            Box(
                Modifier
                    .size(12.dp)
                    .then(
                        if (stufe == 0) {
                            Modifier.border(Dimens.DotRing, MaterialTheme.colorScheme.outline, klein)
                        } else {
                            Modifier.background(stufenFarbe(stufe), klein)
                        },
                    ),
            )
        }
        Text(tr("mehr", "more"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Stufe 0 = leer (nur Ring), 1–4 = `primary` in wachsender Deckkraft (alle mindestens 3:1 zum Hintergrund). */
@Composable
private fun stufenFarbe(stufe: Int): Color {
    val colors = MaterialTheme.colorScheme
    return when (stufe) {
        0 -> Color.Transparent
        1 -> colors.primary.copy(alpha = 0.55f)
        2 -> colors.primary.copy(alpha = 0.70f)
        3 -> colors.primary.copy(alpha = 0.85f)
        else -> colors.primary
    }
}

private fun zusammenfassung(kalender: TrainingsKalender): String =
    tr("An ${kalender.trainingstage} von ${kalender.tageBisHeute} Tagen trainiert", "Trained on ${kalender.trainingstage} of ${kalender.tageBisHeute} days")

private fun tagText(tag: KalenderTag): String {
    val datum = "${tag.datum.toWeekday().kurzform} ${tag.datum.format(TAG_FORMAT)}"
    val teile = listOfNotNull(
        tag.saetze.takeIf { it > 0 }?.saetzeText(),
        tag.aktivitaeten.takeIf { it > 0 }?.let { tr("$it ${if (it == 1) "Aktivität" else "Aktivitäten"}", "$it ${if (it == 1) "activity" else "activities"}") },
    )
    return if (teile.isEmpty()) tr("$datum · kein Training", "$datum · no workout") else "$datum · ${teile.joinToString(" · ")}"
}
