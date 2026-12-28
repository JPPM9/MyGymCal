package com.trainingsapp.app.ui.feature.plans.suggestions

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.graphics.Color
import com.trainingsapp.app.core.common.trainingsText
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.domain.plans.TrainingsTempo
import com.trainingsapp.app.domain.plans.Tempo
import com.trainingsapp.app.domain.plans.PlanUebernahme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.material3.AlertDialog
import com.trainingsapp.app.ui.feature.plans.list.PlaeneErsetzenDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.domain.plans.PlanVorschlag
import com.trainingsapp.app.domain.plans.VorschlagTag

@Composable
fun PlanSuggestionsRoute(
    onNavigateBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onApplied: () -> Unit,
    viewModel: PlanSuggestionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    PlanSuggestionsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onOpenProfile = onOpenProfile,
        onUebernehmen = { vorschlag, ersetzen, archivieren -> viewModel.uebernehmen(vorschlag, ersetzen, archivieren, onApplied) },
    )
}

@Composable
fun PlanSuggestionsScreen(
    uiState: PlanSuggestionsUiState,
    onNavigateBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onUebernehmen: (PlanVorschlag, ersetzen: Boolean, altePlaeneArchivieren: Boolean) -> Unit,
) {
    var bestaetigen by remember { mutableStateOf<PlanVorschlag?>(null) }
    // Zweiter Schritt, wenn danach noch andere aktive Pläne übrig wären: Vorschlag + „ersetzen“ + Anzahl der übrigen.
    var archivFrage by remember { mutableStateOf<Triple<PlanVorschlag, Boolean, Int>?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = tr("Planvorschläge", "Plan suggestions"),
                onBack = onNavigateBack,
                actions = {
                    AppIconButton(onClick = onOpenProfile) {
                        Icon(AppIcons.Profile, contentDescription = tr("Trainingsprofil bearbeiten", "Edit training profile"))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            is PlanSuggestionsUiState.Loading -> Unit
            is PlanSuggestionsUiState.Success -> if (!uiState.profil.istVollstaendig) {
                EmptyState(
                    icon = AppIcons.Suggestions,
                    title = tr("Erzähl kurz, wie du trainierst", "Tell the app how you train"),
                    description = tr("Mit Ziel, Häufigkeit, Zeit und Ausrüstung schlägt die App dir passende Trainingspläne vor.", "With your goal, frequency, time and equipment the app suggests matching training plans."),
                    actionLabel = tr("Profil einrichten", "Set up profile"),
                    onAction = onOpenProfile,
                    modifier = Modifier.padding(padding),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, bottom = Dimens.SpaceL),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                ) {
                    item { ProfilZusammenfassung(uiState.profil, uiState.tempo, uiState.ortName, onOpenProfile) }
                    items(uiState.vorschlaege, key = { it.vorlage.id }) { vorschlag ->
                        VorschlagKarte(vorschlag, uebernimmt = uiState.uebernimmt, onUebernehmen = { bestaetigen = vorschlag })
                    }
                }
            }
        }
    }

    val success = uiState as? PlanSuggestionsUiState.Success
    bestaetigen?.let { vorschlag ->
        val bestehend = success?.bestehendePlaene.orEmpty()
        val gleichnamig = PlanUebernahme.gleichnamigePlaene(vorschlag, bestehend)
        // Beim Aktualisieren belegen die ersetzten Pläne ihre Tage nicht mehr zusätzlich.
        val konflikte = konflikte(vorschlag, bestehend - gleichnamig.toSet())
        val weiter = { ersetzen: Boolean ->
            bestaetigen = null
            val uebrig = if (ersetzen) bestehend.size - gleichnamig.size else bestehend.size
            if (uebrig > 0) archivFrage = Triple(vorschlag, ersetzen, uebrig) else onUebernehmen(vorschlag, ersetzen, false)
        }
        AlertDialog(
            onDismissRequest = { bestaetigen = null },
            title = { Text(tr("„${planText(vorschlag.vorlage.name)}“ übernehmen?", "Use “${planText(vorschlag.vorlage.name)}”?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    if (gleichnamig.isEmpty()) {
                        Text(
                            tr("Es werden ${vorschlag.tage.size} Pläne angelegt: ", "${vorschlag.tage.size} plans will be created: ") +
                                vorschlag.tage.joinToString { "${planText(it.name)} (${it.wochentageText()})" } +
                                tr(". Deine bestehenden Pläne bleiben unverändert; alles lässt sich danach im Plan-Editor anpassen.", ". Your existing plans stay unchanged; you can adjust everything in the plan editor afterwards."),
                        )
                    } else {
                        Text(
                            gleichnamig.joinToString(tr(" und ", " and ")) { tr("„${planText(it.name)}“", "“${planText(it.name)}”") } +
                                tr(" gibt es schon. „Aktualisieren“ ersetzt dort Übungen, Sätze und Wochentage durch den ", " already ${if (gleichnamig.size == 1) "exists" else "exist"}. “Update” replaces the exercises, sets and days with the ") +
                                tr("Vorschlag — auch eigene Änderungen. Historie und Statistik bleiben vollständig erhalten.", "suggestion, overwriting your own changes. History and statistics stay complete."),
                        )
                        Text(
                            tr("„Neu anlegen“ lässt sie unverändert und legt zusätzliche Pläne an.", "“Create new” leaves them unchanged and adds further plans."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (konflikte.isNotEmpty()) {
                        Text(
                            tr("Achtung: ", "Note: ") + konflikte.joinToString(" ") + tr(" An diesen Tagen erscheinen dann mehrere Pläne.", " Several plans will then appear on these days."),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                Row {
                    if (gleichnamig.isNotEmpty()) {
                        TextButton(onClick = { weiter(false) }) { Text(tr("Neu anlegen", "Create new")) }
                    }
                    TextButton(onClick = { weiter(gleichnamig.isNotEmpty()) }) {
                        Text(if (gleichnamig.isEmpty()) tr("Übernehmen", "Use") else tr("Aktualisieren", "Update"))
                    }
                }
            },
            dismissButton = { TextButton(onClick = { bestaetigen = null }) { Text(tr("Abbrechen", "Cancel")) } },
        )
    }
    archivFrage?.let { (vorschlag, ersetzen, anzahl) ->
        PlaeneErsetzenDialog(
            anzahlAktive = anzahl,
            onErsetzen = { archivFrage = null; onUebernehmen(vorschlag, ersetzen, true) },
            onBehalten = { archivFrage = null; onUebernehmen(vorschlag, ersetzen, false) },
            onAbbrechen = { archivFrage = null },
        )
    }
}

@Composable
private fun ProfilZusammenfassung(profil: TrainingProfile, tempo: Tempo, ortName: String?, onOpenProfile: () -> Unit) {
    val text = listOfNotNull(
        profil.ziel?.anzeigename,
        profil.einheitenProWoche?.let { tr("$it× pro Woche", "$it× per week") },
        profil.minutenProEinheit?.let { tr("$it Min.", "$it min") },
        profil.ausruestung?.anzeigename,
        profil.erfahrung?.anzeigename,
    ).joinToString(" · ")
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenProfile) {
        Row(
            modifier = Modifier.padding(start = Dimens.SpaceM, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                AppSectionLabel(tr("Dein Profil", "Your profile"))
                Text(text, style = MaterialTheme.typography.bodyMedium)
                if (profil.fokus.isNotEmpty()) {
                    Text(
                        tr("Fokus: ", "Focus: ") + profil.fokus.sortedBy { it.ordinal }.joinToString { it.anzeigename },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ortName?.let {
                    Text(
                        tr("Ausrüstung nach Ort „$it“", "Equipment from place “$it”"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    tempoText(tempo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AppIconButton(onClick = onOpenProfile) {
                Icon(AppIcons.Edit, contentDescription = tr("Profil ändern", "Change profile"))
            }
        }
    }
}

@Composable
private fun VorschlagKarte(vorschlag: PlanVorschlag, uebernimmt: Boolean, onUebernehmen: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth(), selected = false) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (vorschlag.empfohlen) EmpfohlenBadge()
                Text(planText(vorschlag.vorlage.name), style = MaterialTheme.typography.titleLarge)
                Text(vorschlag.begruendung, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            vorschlag.tage.forEach { tag ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TagVorschau(tag)
            }
            vorschlag.hinweise.forEach { hinweis ->
                Text(hinweis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppPrimaryButton(
                text = tr("Übernehmen", "Use"),
                onClick = onUebernehmen,
                enabled = !uebernimmt,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TagVorschau(tag: VorschlagTag) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(planText(tag.name), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(tag.wochentageText(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(
            tr("≈ ${tag.geschaetzteMinuten} Min. · ${tag.uebungen.sumOf { it.saetze }.saetzeText()}", "≈ ${tag.geschaetzteMinuten} min · ${tag.uebungen.sumOf { it.saetze }.saetzeText()}"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        tag.uebungen.forEach { uebung ->
            Row {
                Text(
                    standardText(uebung.name),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${uebung.saetze} × ${uebung.wiederholungen}${if (uebung.zeitbasiert) " s" else ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        pausenZeile(tag)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmpfohlenBadge() {
    Text(
        tr("Empfohlen für dich", "Recommended for you"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, pillenForm)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

private fun VorschlagTag.wochentageText() = wochentage.joinToString(", ") { it.kurzform }

private fun pausenText(sekunden: Int) = if (sekunden % 60 == 0) tr("${sekunden / 60} Min.", "${sekunden / 60} min") else "$sekunden s"

/** „Pause 90 s“ oder, wenn Grund- und Ergänzungsübungen verschieden pausieren, beide Werte. */
private fun pausenZeile(tag: VorschlagTag): String? {
    val grund = tag.uebungen.firstOrNull { it.rolle.grunduebung }?.pausenSekunden
    val rest = tag.uebungen.firstOrNull { !it.rolle.grunduebung }?.pausenSekunden
    return when {
        grund != null && rest != null && grund != rest ->
            tr("Pause ${pausenText(grund)} bei Grundübungen, sonst ${pausenText(rest)}", "Rest ${pausenText(grund)} for compound lifts, otherwise ${pausenText(rest)}")
        else -> (grund ?: rest)?.let { tr("Pause ${pausenText(it)}", "Rest ${pausenText(it)}") }
    }
}

private fun tempoText(tempo: Tempo): String = if (tempo.istPersoenlich) {
    tr("Dauer geschätzt nach deinem Tempo aus ${tempo.trainings.trainingsText()}.", "Duration estimated from your pace in ${tempo.trainings.trainingsText()}.")
} else {
    tr("Dauer geschätzt mit Richtwerten — ab ${TrainingsTempo.MIN_TRAININGS} abgeschlossenen Trainings nach deinem eigenen Tempo.", "Duration estimated with standard values. From ${TrainingsTempo.MIN_TRAININGS} completed workouts on, it uses your own pace.")
}

private fun konflikte(vorschlag: PlanVorschlag, bestehend: List<TrainingPlan>): List<String> {
    val neueTage = vorschlag.tage.flatMap { it.wochentage }.toSet()
    return neueTage.sortedBy { it.ordinal }.mapNotNull { tag ->
        val belegt = bestehend.filter { tag in it.wochentage }
        if (belegt.isEmpty()) null else tr("${tag.anzeigename} ist schon für ${belegt.joinToString { "„${planText(it.name)}“" }} eingeplant.", "${tag.anzeigename} is already taken by ${belegt.joinToString { "“${planText(it.name)}”" }}.")
    }
}
