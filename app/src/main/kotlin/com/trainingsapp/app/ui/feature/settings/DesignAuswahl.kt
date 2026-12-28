package com.trainingsapp.app.ui.feature.settings

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import com.trainingsapp.app.core.common.tr
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.farbenVon
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import com.trainingsapp.app.core.designsystem.theme.stilVon
import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import com.trainingsapp.app.data.preferences.Aussehen

/** Vorschau-Kacheln: jede zeigt eine Mini-Startseite in den echten Farben, Ecken und Schriften des Designs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesignAuswahl(aussehen: Aussehen, dunkel: Boolean, onWaehlen: (AppDesign) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
        maxItemsInEachRow = 3,
    ) {
        AppDesign.entries.forEach { design ->
            val gewaehlt = design == aussehen.design
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Dimens.RadiusM))
                    .selectable(selected = gewaehlt, role = Role.RadioButton, onClick = { onWaehlen(design) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            ) {
                Vorschau(Aussehen(design, aussehen.akzent), dunkel, gewaehlt)
                Text(
                    design.anzeigename,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (gewaehlt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = Dimens.SpaceXs),
                )
            }
        }
        // Füllt die letzte Reihe auf, damit alle Kacheln gleich breit sind.
        repeat((3 - AppDesign.entries.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun Vorschau(aussehen: Aussehen, dunkel: Boolean, gewaehlt: Boolean) {
    val (farben, ext) = remember(aussehen, dunkel) { farbenVon(aussehen, dunkel) }
    val stil = stilVon(aussehen.design)
    val aussen = RoundedCornerShape(Dimens.RadiusM)
    val karte = RoundedCornerShape(10.dp * stil.ecken)
    val rand = if (gewaehlt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .clearAndSetSemantics {}
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(aussen)
            .background(farben.background)
            .border(if (gewaehlt) 3.dp else 1.dp, rand, aussen)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Aa 80",
            color = farben.onSurface,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = stil.titelSchrift, fontWeight = stil.titelGewicht),
            maxLines = 1,
        )
        Box(Modifier.fillMaxWidth().height(28.dp).clip(karte).background(ext.heroBrush).border(1.dp, ext.rand, karte)) {
            stil.heroBild?.let { Image(painterResource(it), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
        }
        Box(Modifier.fillMaxWidth().height(18.dp).clip(karte).background(ext.flaecheBrush).border(1.dp, ext.rand, karte)) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(horizontal = 6.dp).fillMaxWidth(0.6f).height(4.dp)
                    .background(farben.primary, CircleShape),
            )
        }
        Box(Modifier.fillMaxWidth().height(14.dp).background(ext.heroAction, if (stil.pillen) CircleShape else RoundedCornerShape(3.dp)))
    }
}

/** Farbpunkte; der erste ist die eigene Farbe des Designs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AkzentAuswahl(aussehen: Aussehen, dunkel: Boolean, onWaehlen: (Akzent) -> Unit) {
    FlowRow(modifier = Modifier.selectableGroup()) {
        Akzent.entries.forEach { akzent ->
            val (farben, ext) = remember(aussehen.design, akzent, dunkel) { farbenVon(Aussehen(aussehen.design, akzent), dunkel) }
            val gewaehlt = akzent == aussehen.akzent
            Box(
                modifier = Modifier
                    .size(Dimens.TouchTarget)
                    .clip(CircleShape)
                    .selectable(selected = gewaehlt, role = Role.RadioButton, onClick = { onWaehlen(akzent) })
                    .semantics { contentDescription = tr("Akzentfarbe ${akzent.anzeigename}", "Accent colour ${akzent.anzeigename}") },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(ext.action, CircleShape)
                        .border(if (gewaehlt) 3.dp else 1.dp, if (gewaehlt) farben.onSurface else farben.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (gewaehlt) Icon(AppIcons.Check, contentDescription = null, tint = ext.onAction, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Zwei bis drei gleich breite Felder in einer Leiste, genau eines ist gewählt. */
@Composable
internal fun <T> Segmente(optionen: List<T>, gewaehlt: T, beschriftung: (T) -> String, onWaehlen: (T) -> Unit) {
    val ext = MaterialTheme.extendedColors
    val bewegt = rememberAnimationenAktiv()
    Row(modifier = Modifier.fillMaxWidth().clip(pillenForm).background(ext.feld).selectableGroup()) {
        optionen.forEach { option ->
            val aktiv = option == gewaehlt
            val flaeche by animateColorAsState(
                if (aktiv) ext.heroAction else Color.Transparent, Motion.spec(aktiv = bewegt), label = "Segment",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.TouchTarget)
                    .clip(pillenForm)
                    .background(flaeche)
                    .selectable(selected = aktiv, role = Role.RadioButton, onClick = { onWaehlen(option) })
                    .padding(horizontal = Dimens.SpaceXs, vertical = Dimens.SpaceXxs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    beschriftung(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (aktiv) ext.onHeroAction else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
