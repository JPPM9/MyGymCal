package com.trainingsapp.app.ui.feature.session.active

import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.wrapContentHeight
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.appFlaeche
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.FlowRow
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberLarge
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.component.AppProgressBar
import com.trainingsapp.app.core.designsystem.icons.AppIcons

@Composable
internal fun RestTimerBar(timer: RestTimerState, onAdjust: (Int) -> Unit, onSkip: () -> Unit, onVergroessern: () -> Unit) {
    val tonKnopf = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.extendedColors.feld)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceXs)
            .appFlaeche(RoundedCornerShape(Dimens.RadiusXl))
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // FlowRow: bei großer Schrift rutschen die Knöpfe in die nächste Zeile, statt abgeschnitten zu werden.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                val min = timer.verbleibendSekunden / 60
                val sek = (timer.verbleibendSekunden % 60).toString().padStart(2, '0')
                Text(
                    if (timer.istAbgelaufen) tr("Pause vorbei", "Rest is over") else "$min:$sek",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.numberLarge,
                    // Nur Zeit und Uhr öffnen die große Ansicht, damit ein knapper Tipp neben „+30 s“ das nicht tut.
                    modifier = Modifier.heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClickLabel = tr("Pause groß anzeigen", "Show rest full screen"), onClick = onVergroessern)
                        .wrapContentHeight().padding(horizontal = 6.dp).semantics { contentDescription = tr("Pause ${timer.exerciseName}: $min Minuten $sek Sekunden", "Rest ${timer.exerciseName}: $min min $sek sec") },
                )
                if (!timer.istAbgelaufen) {
                    TextButton(
                        onClick = { onAdjust(-30) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = tonKnopf,
                    ) { Text("−30 s", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface) }
                }
                TextButton(
                    onClick = { onAdjust(30) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = tonKnopf,
                ) { Text("+30 s", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface) }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                ) {
                    Text(
                        if (timer.istAbgelaufen) tr("Schließen", "Close") else tr("Überspringen", "Skip"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            AppProgressBar(progress = timer.fortschritt, modifier = Modifier.padding(end = 8.dp))
        }
    }
}
