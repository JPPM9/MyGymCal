package com.trainingsapp.app.ui.feature.session.common

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.SetEntry

/**
 * „Satz 1 (40 kg × 12) sieht nach Aufwärmen aus“ — bleibt stehen, bis der Nutzer antwortet,
 * und blockiert nichts. Gleich im laufenden Training und im Trainingsdetail der Historie.
 */
@Composable
fun AufwaermHinweis(
    saetze: List<SetEntry>,
    onAufwaermsatz: () -> Unit,
    onNein: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (saetze.isEmpty()) return
    val mehrere = saetze.size > 1
    val nummern = saetze.map { it.satzNummer }
    val titel = if (mehrere) {
        tr("Sätze ${nummern.joinToString(", ")} sehen nach Aufwärmen aus", "Sets ${nummern.joinToString(", ")} look like warm-ups")
    } else {
        val satz = saetze.single()
        tr("Satz ${satz.satzNummer} (${satz.gewichtKg.formatKg()} kg × ${satz.wiederholungen}) sieht nach Aufwärmen aus", "Set ${satz.satzNummer} (${satz.gewichtKg.formatKg()} kg × ${satz.wiederholungen}) looks like a warm-up")
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.extendedColors.feld, RoundedCornerShape(Dimens.RadiusM))
            .padding(start = Dimens.SpaceM, end = Dimens.SpaceXs, top = Dimens.SpaceS),
    ) {
        Text(titel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            tr("Aufwärmsätze zählen nicht für Volumen, Rekorde und Trends.", "Warm-up sets do not count for volume, records and trends."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.align(Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onNein, modifier = Modifier.heightIn(min = Dimens.TouchTarget)) {
                Text(tr("Nein", "No"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = onAufwaermsatz, modifier = Modifier.heightIn(min = Dimens.TouchTarget)) {
                Text(if (mehrere) tr("Aufwärmsätze", "Warm-up sets") else tr("Aufwärmsatz", "Warm-up set"))
            }
        }
    }
}
