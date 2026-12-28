package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.domain.motivation.AbschlussStand
import com.trainingsapp.app.core.designsystem.theme.Dimens
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.MaterialTheme
import com.trainingsapp.app.core.common.formatVolumen
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import com.trainingsapp.app.core.designsystem.component.KvZeile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatDuration
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.totalVolume
import java.time.Duration

internal fun NeuerPersonalRecord.artLabel(): String = when {
    gewichtsPr && staerksterSatz -> tr("Höchstgewicht & stärkster Satz", "top weight & strongest set")
    gewichtsPr -> tr("Höchstgewicht", "top weight")
    else -> tr("stärkster Satz", "strongest set")
}

@Composable
internal fun SessionSummaryContent(
    uiState: ActiveSessionUiState,
    animAktiv: Boolean,
    onHaptik: (HapticFeedbackType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val levelUpNachher = uiState.abschlussStand?.takeIf { it.istLevelUp }?.nachher
    val hatRekorde = uiState.sessionPrs.isNotEmpty()
    val besondererMoment = levelUpNachher != null || hatRekorde
    val momentZeile: String? = when {
        levelUpNachher != null && hatRekorde ->
            tr("Level ${levelUpNachher.level} erreicht (${levelUpNachher.name}) · ${rekordKurzText(uiState.sessionPrs)}", "Reached level ${levelUpNachher.level} (${levelUpNachher.name}) · ${rekordKurzText(uiState.sessionPrs)}")
        levelUpNachher != null ->
            tr("Level ${levelUpNachher.level} erreicht · ${levelUpNachher.name}", "Reached level ${levelUpNachher.level} · ${levelUpNachher.name}")
        hatRekorde ->
            rekordKurzText(uiState.sessionPrs)
        else -> null
    }

    var kopfErschienen by rememberSaveable { mutableStateOf(!animAktiv) }
    var haptikGespielt by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(animAktiv) { kopfErschienen = true }
    LaunchedEffect(besondererMoment) {
        if (besondererMoment && !haptikGespielt) {
            haptikGespielt = true
            onHaptik(HapticFeedbackType.LongPress)
        }
    }
    val pokalAlpha by animateFloatAsState(
        targetValue = if (!animAktiv || kopfErschienen) 1f else 0f,
        animationSpec = Motion.spec(Motion.LANG_MS, easing = Motion.EinblendenEasing, aktiv = animAktiv),
        label = "PokalAlpha",
    )
    val pokalScale by animateFloatAsState(
        targetValue = if (!animAktiv || kopfErschienen) 1f else if (besondererMoment) 0.82f else 0.92f,
        animationSpec = Motion.spec(Motion.LANG_MS, easing = Motion.StandardEasing, aktiv = animAktiv),
        label = "PokalScale",
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    AppIcons.Achievements,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            alpha = pokalAlpha
                            scaleX = pokalScale
                            scaleY = pokalScale
                        },
                )
                Spacer(Modifier.height(8.dp))
                Text(tr("Training abgeschlossen", "Workout completed"), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
                if (momentZeile != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        momentZeile,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryStatTile(
                    label = tr("Dauer", "Duration"),
                    value = uiState.dauerSekunden?.let { formatDuration(it) } ?: "–",
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = tr("Volumen", "Volume"),
                    value = "${uiState.loggedSets.totalVolume().formatVolumen()} kg",
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = tr("Sätze", "Sets"),
                    value = "${uiState.loggedSets.size}",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        uiState.xpGewonnen?.let { xp ->
            item {
                XpAbschlussBlock(xp = xp, abschluss = uiState.abschlussStand, animAktiv = animAktiv)
            }
        }
        if (uiState.rivalenVergleiche.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummarySectionLabel(tr("Rivalen-Vergleich (simuliert)", "Rival comparison (simulated)"))
                    uiState.rivalenVergleiche.forEach { vergleich ->
                        KvZeile(
                            name = vergleich.uebung,
                            wert = "≈ ${vergleich.duKg} kg",
                            zweitzeile = vergleich.text,
                        )
                    }
                }
            }
        }
        if (uiState.sessionPrs.isNotEmpty()) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        SummarySectionLabel(tr("Neue persönliche Rekorde", "New personal records"))
                        uiState.sessionPrs.forEach { pr ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(AppIcons.Achievements, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${standardText(pr.exerciseName)} (${pr.artLabel()})", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        if (uiState.neueErfolge.isNotEmpty()) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        SummarySectionLabel(tr("Erfolge freigeschaltet", "Achievements unlocked"))
                        uiState.neueErfolge.forEach { erfolg ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(erfolg.titel, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text(erfolg.beschreibung, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun rekordKurzText(prs: List<NeuerPersonalRecord>): String =
    if (prs.size == 1) tr("Neuer Rekord bei ${standardText(prs.single().exerciseName)}", "New record: ${standardText(prs.single().exerciseName)}") else tr("${prs.size} neue persönliche Rekorde", "${prs.size} new personal records")

@Composable
private fun XpAbschlussBlock(xp: Int, abschluss: AbschlussStand?, animAktiv: Boolean) {
    var xpGezaehlt by rememberSaveable { mutableStateOf(false) }
    var xpStart by remember { mutableStateOf(false) }
    if (!animAktiv && !xpGezaehlt) xpGezaehlt = true
    val sollZaehlen = animAktiv && !xpGezaehlt && xp > 0
    LaunchedEffect(sollZaehlen, xp) {
        if (sollZaehlen) xpStart = true
    }
    val stand by animateIntAsState(
        targetValue = when {
            !sollZaehlen -> xp
            xpStart -> xp
            else -> 0
        },
        animationSpec = Motion.spec(Motion.LANG_MS, easing = Motion.EinblendenEasing, aktiv = animAktiv),
        label = "TrainingXp",
        finishedListener = { if (xpStart) xpGezaehlt = true },
    )
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        Text(
            "+${stand.formatTausend()} XP",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineMedium,
        )
        if (abschluss != null) {
            AppBalken(abschluss.nachher.anteil)
            Text(
                tr("Level ${abschluss.nachher.level} · ${abschluss.nachher.name} · noch ${abschluss.nachher.xpBisNaechstes.formatTausend()} XP bis Level ${abschluss.nachher.level + 1}", "Level ${abschluss.nachher.level} · ${abschluss.nachher.name} · ${abschluss.nachher.xpBisNaechstes.formatTausend()} XP to level ${abschluss.nachher.level + 1}"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(Dimens.SpaceXs))
            KvZeile(
                name = tr("Liga · ${abschluss.liga.stufe.anzeigename}", "League · ${abschluss.liga.stufe.anzeigename}"),
                wert = tr("Platz ${abschluss.liga.platz}/${abschluss.liga.plaetze.size}", "Rank ${abschluss.liga.platz}/${abschluss.liga.plaetze.size}"),
                zweitzeile = abschluss.liga.standText,
            )
        }
    }
}

@Composable
private fun SummarySectionLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun SummaryStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}
