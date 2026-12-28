package com.trainingsapp.app.ui.feature.session.common

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatSekunden
import com.trainingsapp.app.data.model.kurzText
import com.trainingsapp.app.data.model.istZeitsatz
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.domain.history.TrendRichtung

/**
 * Eine Satzzeile für laufendes Training und Historie: Nummer, Gewicht × Wiederholungen mit
 * gleich breiten Ziffern, Satz-Typ und — falls es einen Vergleich gibt — der Trend gegenüber
 * demselben Satz im letzten Training.
 */
@Composable
fun SetRow(
    set: SetEntry,
    trend: SatzTrend?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val details = buildList {
        if (set.satzTyp != SatzTyp.NORMAL) add(set.satzTyp.anzeigename)
        set.rpe?.let { add("RPE ${it.formatKg()}") }
        set.rir?.let { add("RIR $it") }
    }.joinToString(" · ")
    val beschreibung = buildString {
        if (set.istZeitsatz) {
            append(tr("Satz ${set.satzNummer}: ${set.kurzText()}", "Set ${set.satzNummer}: ${set.kurzText()}"))
        } else {
            append(tr("Satz ${set.satzNummer}: ${set.gewichtKg.formatKg()} Kilogramm, ${set.wiederholungen} Wiederholungen", "Set ${set.satzNummer}: ${set.gewichtKg.formatKg()} kilograms, reps: ${set.wiederholungen}"))
        }
        if (details.isNotEmpty()) append(", $details")
        trend?.let { append(", ${it.richtung.beschreibung()}"); if (it.hatUnterschied) append(" ${it.text}") }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .let { if (onClick != null) it.clickable(onClickLabel = tr("Satz bearbeiten", "Edit set"), onClick = onClick) else it }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { contentDescription = beschreibung },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(MaterialTheme.extendedColors.feld, punktForm)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text("${set.satzNummer}", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            }
            Column(modifier = Modifier.weight(1f).clearAndSetSemantics {}) {
                // Passt der Trend nicht neben die Zahlen (schmales Display, große Schrift), rutscht er
                // darunter — die Zahlen selbst brechen nie um.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (set.istZeitsatz) {
                            if (set.gewichtKg > 0.0) {
                                Text("+${set.gewichtKg.formatKg()}", style = MaterialTheme.typography.numberMedium, color = colors.onSurface, softWrap = false)
                                Text("kg ·", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, softWrap = false, modifier = Modifier.padding(bottom = 2.dp))
                            }
                            Text((set.dauerSekunden ?: 0).formatSekunden(), style = MaterialTheme.typography.numberMedium, color = colors.onSurface, softWrap = false)
                        } else {
                            Text(set.gewichtKg.formatKg(), style = MaterialTheme.typography.numberMedium, color = colors.onSurface, softWrap = false)
                            Text("kg ×", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, softWrap = false, modifier = Modifier.padding(bottom = 2.dp))
                            Text("${set.wiederholungen}", style = MaterialTheme.typography.numberMedium, color = colors.onSurface, softWrap = false)
                        }
                    }
                    trend?.let { TrendPill(it) }
                }
                if (details.isNotEmpty()) {
                    Text(details, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun TrendPill(trend: SatzTrend, modifier: Modifier = Modifier) {
    val ext = MaterialTheme.extendedColors
    val colors = MaterialTheme.colorScheme
    val (inhalt, flaeche, icon) = when (trend.richtung) {
        TrendRichtung.HOCH -> Triple(ext.success, ext.successContainer, AppIcons.TrendUp)
        TrendRichtung.GLEICH -> Triple(colors.onSurfaceVariant, MaterialTheme.extendedColors.feld, AppIcons.TrendFlat)
        TrendRichtung.RUNTER -> Triple(ext.decline, ext.declineContainer, AppIcons.TrendDown)
    }
    Row(
        modifier = modifier
            .background(flaeche, pillenForm)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = inhalt, modifier = Modifier.size(14.dp))
        Text(trend.text, style = MaterialTheme.typography.labelMedium, color = inhalt)
    }
}

private fun TrendRichtung.beschreibung() = when (this) {
    TrendRichtung.HOCH -> tr("besser als letztes Mal:", "better than last time:")
    TrendRichtung.GLEICH -> tr("ähnlich wie letztes Mal", "similar to last time")
    TrendRichtung.RUNTER -> tr("weniger als letztes Mal:", "less than last time:")
}
