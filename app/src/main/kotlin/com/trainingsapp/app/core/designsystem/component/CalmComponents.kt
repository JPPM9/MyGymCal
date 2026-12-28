package com.trainingsapp.app.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.animierterStand
import com.trainingsapp.app.core.designsystem.theme.druckEffekt
import com.trainingsapp.app.domain.profil.initialen
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv

// Bausteine der ruhigen Oberfläche (Komponenten Phase 3): ohne Karte, ohne Rand, nur Abstand.

/** Balken ohne Karte: Spur `outlineVariant`, Füllung `primary`, Höhe [Dimens.BarHeight], füllt sich dezent. */
@Composable
fun AppBalken(progress: Float, modifier: Modifier = Modifier) {
    val stand by animierterStand(progress)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.BarHeight)
            .clip(punktForm)
            .background(MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            Modifier
                .fillMaxWidth(stand)
                .height(Dimens.BarHeight)
                .clip(punktForm)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** ZahlBlock: Label, Zahl mit Einheit (die Einheit darf umbrechen), eine Kontextzeile; zählt beim ersten Erscheinen kurz hoch. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZahlBlock(
    label: String,
    zahl: String,
    einheit: String?,
    zahlStil: TextStyle,
    modifier: Modifier = Modifier,
    kontext: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val aktiv = rememberAnimationenAktiv()
    val zerlegt = remember(zahl) { Motion.zerlegeGanzzahl(zahl) }
    var hatHochgezaehlt by rememberSaveable { mutableStateOf(false) }
    var starte by remember { mutableStateOf(false) }
    if (!aktiv && zerlegt != null && zerlegt.betrag > 0 && !hatHochgezaehlt) {
        hatHochgezaehlt = true
    }
    val sollZaehlen = aktiv && !hatHochgezaehlt && zerlegt != null && zerlegt.betrag > 0
    LaunchedEffect(sollZaehlen, zerlegt?.betrag) {
        if (sollZaehlen) starte = true
    }
    val gezaehlt by animateIntAsState(
        targetValue = when {
            !sollZaehlen -> zerlegt?.betrag ?: 0
            starte -> zerlegt.betrag
            else -> 0
        },
        animationSpec = Motion.spec(Motion.MITTEL_MS, easing = Motion.EinblendenEasing, aktiv = aktiv),
        label = "ZahlBlock",
        finishedListener = { if (starte) hatHochgezaehlt = true },
    )
    val anzeigeZahl = if (sollZaehlen) zerlegt.formatiere(gezaehlt) else zahl
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        AppSectionLabel(label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            verticalArrangement = Arrangement.Bottom,
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            Text(anzeigeZahl, color = colors.onSurface, style = zahlStil)
            if (einheit != null) {
                Text(
                    einheit,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = Dimens.SpaceXxs),
                )
            }
        }
        if (kontext != null) {
            Text(kontext, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Zeile `1fr auto`: Name links (darf umbrechen), Wert rechts in Zahl-Schrift, optionale Zweitzeile. */
@Composable
fun KvZeile(
    name: String,
    wert: String,
    modifier: Modifier = Modifier,
    zweitzeile: String? = null,
    nameFarbe: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalAlignment = Alignment.Top) {
            Text(name, color = nameFarbe, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(wert, color = colors.onSurface, style = MaterialTheme.typography.numberSmall)
        }
        if (zweitzeile != null) {
            Text(zweitzeile, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Textbutton, mindestens 48 dp hoch, Farbe `primary`. */
@Composable
fun TextAktion(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    // Mit Tonfläche, damit die Aktion als Knopf erkennbar ist und nicht wie Fließtext aussieht.
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = Dimens.TouchTarget),
        shape = pillenForm,
        colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.extendedColors.feld, contentColor = MaterialTheme.colorScheme.onSurface, disabledContainerColor = MaterialTheme.extendedColors.feld),
        contentPadding = PaddingValues(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceXs),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Auswahl-Chip (Zeitraum, Geschlecht): Pille, 48 dp hoch; aktiv in der Aktionsfarbe, inaktiv auf der Tonfläche. */
@Composable
fun AuswahlChip(text: String, aktiv: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ext = MaterialTheme.extendedColors
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .sizeIn(minWidth = Dimens.TouchTarget, minHeight = Dimens.TouchTarget)
            .clip(pillenForm)
            .background(if (aktiv) ext.heroAction else ext.feld)
            .selectable(selected = aktiv, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Dimens.SpaceM),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (aktiv) ext.onHeroAction else colors.onSurface,
        )
    }
}

/** LeerzustandsBlock: Titel, Text, ein Textbutton zur nächsten sinnvollen Stelle. Keine Fläche, keine Illustration. */
@Composable
fun LeerBlock(
    titel: String,
    text: String,
    modifier: Modifier = Modifier,
    aktionLabel: String? = null,
    onAktion: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        Text(
            titel,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (aktionLabel != null && onAktion != null) TextAktion(aktionLabel, onClick = onAktion)
    }
}

/** Auswahlpunkt (Mehrfachauswahl): 24 dp, leer = Ring 2 dp `outline`, gewählt = gefüllt `primary` mit Haken in `background`. */
@Composable
fun AuswahlPunkt(gewaehlt: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(punktForm)
            .then(
                if (gewaehlt) Modifier.background(colors.primary) else Modifier.border(Dimens.DotRing, colors.outline, punktForm),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (gewaehlt) {
            Icon(
                AppIcons.Check,
                contentDescription = null,
                tint = colors.background,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Primäraktion der Seite als Pille (52 dp, `heroAction`), verankert unten über der Navigation. */
@Composable
fun HauptPille(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClickLabel: String? = null,
) {
    val ext = MaterialTheme.extendedColors
    val quelle = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.ButtonHeight)
            .druckEffekt(quelle)
            .clip(pillenForm)
            .background(ext.heroAction)
            .clickable(quelle, LocalIndication.current, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.SpaceL),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ext.onHeroAction)
        Text(text, color = ext.onHeroAction, style = MaterialTheme.typography.titleMedium)
    }
}

/** Zeile, die eine weitere Seite öffnet: Symbol, Titel, Zweitzeile, Pfeil. */
@Composable
fun NavZeile(titel: String, text: String, icon: ImageVector, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary)
        Column(Modifier.weight(1f)) {
            Text(titel, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(text, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(AppIcons.Weiter, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

/** Kreis mit den Anfangsbuchstaben des Namens, ohne Namen ein Personen-Symbol. */
@Composable
fun Avatar(name: String, groesse: Dp, modifier: Modifier = Modifier) {
    val ext = MaterialTheme.extendedColors
    Box(modifier = modifier.size(groesse).clip(punktForm).background(ext.action), contentAlignment = Alignment.Center) {
        val initialen = initialen(name)
        if (initialen.isEmpty()) {
            Icon(AppIcons.Profile, contentDescription = null, tint = ext.onAction, modifier = Modifier.size(groesse * 0.6f))
        } else {
            Text(
                initialen,
                color = ext.onAction,
                // An die Kreisgröße gebunden, nicht an die Systemschrift: sonst ragen die Buchstaben heraus.
                style = MaterialTheme.typography.titleLarge.copy(fontSize = with(LocalDensity.current) { (groesse * 0.4f).toSp() }, lineHeight = TextUnit.Unspecified),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}
