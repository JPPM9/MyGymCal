package com.trainingsapp.app.core.designsystem.component

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.trainingsapp.app.core.designsystem.theme.animierterStand
import com.trainingsapp.app.core.designsystem.theme.druckEffekt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.Dp
import com.trainingsapp.app.core.designsystem.theme.appFlaeche
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors

/**
 * Gruppenfläche (Fläche statt Rand), siehe [appFlaeche]. Nur dort einsetzen, wo sie
 * Zusammengehöriges gruppiert; sonst Abstand statt Karte. [onLongClick] und [selected] dienen Auswahlmodi (Mehrfachlöschen),
 * die Auswahl bekommt einen Ring, weil sie als Zustand sichtbar sein muss.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Dimens.RadiusXl)
    val quelle = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.druckEffekt(quelle) else Modifier)
            .then(if (selected) Modifier.clip(shape).background(colors.secondaryContainer) else Modifier.appFlaeche(shape))
            .let { if (selected) it.border(width = 2.dp, color = colors.primary, shape = shape) else it }
            .let {
                when {
                    onLongClick != null -> it.combinedClickable(
                        interactionSource = quelle,
                        indication = LocalIndication.current,
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                        onLongClickLabel = onLongClickLabel,
                    )
                    onClick != null -> it.clickable(quelle, LocalIndication.current, onClick = onClick)
                    else -> it
                }
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) { content() }
    }
}

/** [AppCard] mit Innenabstand und Spalte: die übliche Gruppe aus Abschnitts-Label und Inhalt. */
@Composable
fun AppGruppe(abstand: Dp = Dimens.SpaceS, content: @Composable ColumnScope.() -> Unit) {
    val spalte = Arrangement.spacedBy(abstand)
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(Dimens.ScreenPadding), verticalArrangement = spalte, content = content)
    }
}

/**
 * Rundes Icon-Tippziel mit mindestens 48 dp. [filled] gibt eine sichtbare Fläche (z. B. ± an
 * Zahlenfeldern), sonst ist der Button transparent wie in einer Top-Bar.
 */
@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .sizeIn(minWidth = Dimens.TouchTarget, minHeight = Dimens.TouchTarget)
            .clip(if (filled) RoundedCornerShape(Dimens.RadiusS) else pillenForm)
            .background(if (filled) MaterialTheme.extendedColors.feld else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.38f),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) { content() }
    }
}

/** Kopfzeile der Screens: Titel, optional Zurück und Aktionen rechts. */
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = if (onBack != null) 4.dp else Dimens.ScreenPadding, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            AppIconButton(onClick = onBack) {
                Icon(AppIcons.Back, contentDescription = tr("Zurück", "Back"))
            }
        }
        Text(
            title,
            style = if (onBack != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** Gefüllte Hauptaktion („Training starten“, „Speichern“). */
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val ext = MaterialTheme.extendedColors
    AppButtonContent(
        text = text,
        icon = icon,
        container = ext.action,
        content = ext.onAction,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    )
}

/** Zweitrangige Aktion auf neutraler Fläche („Verwerfen“, „Importieren“). */
@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    AppButtonContent(
        text = text,
        icon = icon,
        container = MaterialTheme.extendedColors.feld,
        content = MaterialTheme.colorScheme.onSurface,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    )
}

@Composable
private fun AppButtonContent(
    text: String,
    icon: ImageVector?,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    // Deaktiviert nach Material-3-Muster: neutrale Fläche statt abgeblendeter Akzentfarbe —
    // sonst wirkt ein gesperrter Button auf den ersten Blick aktiv.
    val onSurface = MaterialTheme.colorScheme.onSurface
    val flaeche = if (enabled) container else onSurface.copy(alpha = 0.12f)
    val inhalt = if (enabled) content else onSurface.copy(alpha = 0.38f)
    val quelle = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = Dimens.ButtonHeight)
            .druckEffekt(quelle)
            .clip(RoundedCornerShape(Dimens.RadiusM))
            .background(flaeche)
            .clickable(quelle, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            // 12 statt 20 dp: Knöpfe in einer Reihe („−250 ml | +250 ml | +500 ml“) bleiben auch bei großer Schrift einzeilig.
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = inhalt, modifier = Modifier.size(20.dp))
        }
        Text(text, color = inhalt, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Filter-/Auswahl-Chip (Zeiträume, Muskelgruppen, Satz-Typen). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFilterChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        modifier = modifier.height(36.dp),
        shape = pillenForm,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = colors.onSurface,
            selectedContainerColor = colors.secondaryContainer,
            selectedLabelColor = colors.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outlineVariant,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** Fortschrittsbalken (Ziele, Pausen-Timer, Wochenziel). */
@Composable
fun AppProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val stand by animierterStand(progress)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(punktForm)
            .background(MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(stand)
                .height(8.dp)
                .clip(punktForm)
                .background(MaterialTheme.extendedColors.action),
        )
    }
}

/** Abschnitts-Label über Karteninhalten („Heute“, „Daten“). */
@Composable
fun AppSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() },
    )
}

/** Einheitliche Farben für Eingabefelder auf Karten und Screens. */
@Composable
fun appTextFieldColors(): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.extendedColors.feld,
        unfocusedContainerColor = MaterialTheme.extendedColors.feld,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outlineVariant,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.onSurfaceVariant,
        cursorColor = colors.primary,
        focusedLeadingIconColor = colors.onSurface,
        unfocusedLeadingIconColor = colors.onSurfaceVariant,
    )
}
