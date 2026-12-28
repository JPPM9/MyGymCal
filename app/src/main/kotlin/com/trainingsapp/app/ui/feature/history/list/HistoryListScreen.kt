package com.trainingsapp.app.ui.feature.history.list

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.core.common.formatDuration
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.common.saetzeMitVerb
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.core.common.trainingsText
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.component.AuswahlPunkt
import com.trainingsapp.app.core.designsystem.component.LeerBlock
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.animiertesElement
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val monatsFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Sprache.locale)

@Composable
fun HistoryListScreen(
    uiState: HistoryListUiState,
    onZeitraumChange: (HistoryZeitraum) -> Unit,
    onExerciseFilterChange: (Long?) -> Unit,
    onSucheChange: (String) -> Unit,
    onResetFilter: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onStartTraining: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onOpenAktivitaet: (Aktivitaet) -> Unit,
    umschalter: @Composable () -> Unit = {},
) {
    val auswahl = (uiState as? HistoryListUiState.Success)?.takeIf { it.selectionMode }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Zurück beendet zuerst den Auswahlmodus, statt den Screen zu verlassen.
    BackHandler(enabled = auswahl != null) { onClearSelection() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (auswahl != null) {
                AppTopBar(
                    title = tr("${auswahl.selectedIds.size} ausgewählt", "${auswahl.selectedIds.size} selected"),
                    actions = {
                        AppIconButton(onClick = { showDeleteDialog = true }) {
                            Icon(AppIcons.Delete, contentDescription = tr("Auswahl löschen", "Delete selection"))
                        }
                        AppIconButton(onClick = onClearSelection) {
                            Icon(AppIcons.Close, contentDescription = tr("Auswahl beenden", "End selection"))
                        }
                    },
                )
            } else {
                Column {
                    AppTopBar(title = tr("Fortschritt", "Progress"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            }
        },
    ) { padding ->
        when (uiState) {
            is HistoryListUiState.Loading -> Unit
            is HistoryListUiState.Success -> {
                if (!uiState.hatTrainings) {
                    LeerBlock(
                        titel = tr("Noch keine Trainings", "No workouts yet"),
                        text = tr("Sobald du ein Training beendest, erscheint es hier — mit Dauer, Volumen und deinen Rekorden.", "When you finish a workout, it appears here with duration, volume and your records."),
                        aktionLabel = tr("Training starten", "Start workout"),
                        onAktion = onStartTraining,
                        modifier = Modifier.padding(padding).padding(Dimens.ScreenPadding),
                    )
                } else {
                    Column(modifier = Modifier.padding(padding)) {
                        FilterBereich(uiState, onSucheChange, onZeitraumChange, onExerciseFilterChange)
                        if (uiState.months.isEmpty()) {
                            LeerBlock(
                                titel = tr("Keine Treffer", "No results"),
                                text = tr("Kein Training passt zu Suche und Filter.", "No workout matches the search and filters."),
                                aktionLabel = tr("Filter zurücksetzen", "Reset filters"),
                                onAktion = onResetFilter,
                                modifier = Modifier.padding(Dimens.ScreenPadding),
                            )
                        } else {
                            HistoryListe(uiState, onOpenSession, onToggleSelection, onOpenAktivitaet)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && auswahl != null) {
        val ausgewaehlt = auswahl.sessions.filter { it.session.id in auswahl.selectedIds }
        val anzahl = ausgewaehlt.size
        ConfirmDeleteDialog(
            title = if (anzahl == 1) tr("Training löschen?", "Delete workout?") else tr("$anzahl Trainings löschen?", "Delete $anzahl workouts?"),
            text = tr("Insgesamt ${ausgewaehlt.sumOf { it.setCount }.saetzeMitVerb("wird", "werden")} entfernt. Statistiken, ", "In total ${ausgewaehlt.sumOf { it.setCount }.saetzeMitVerb("will be", "will be")} removed. Statistics, ") +
                tr("Rekorde und Erfolge werden neu berechnet. Das lässt sich nicht rückgängig machen.", "records and achievements are recalculated. This cannot be undone."),
            onConfirm = {
                showDeleteDialog = false
                onDeleteSelected()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBereich(
    uiState: HistoryListUiState.Success,
    onSucheChange: (String) -> Unit,
    onZeitraumChange: (HistoryZeitraum) -> Unit,
    onExerciseFilterChange: (Long?) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
    ) {
        OutlinedTextField(
            value = uiState.filter.suche,
            onValueChange = onSucheChange,
            placeholder = { Text(tr("Training, Übung oder Sport suchen", "Search workout, exercise or sport")) },
            leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.filter.suche.isNotEmpty()) {
                    AppIconButton(onClick = { onSucheChange("") }) {
                        Icon(AppIcons.Close, contentDescription = tr("Suche leeren", "Clear search"))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(Dimens.RadiusS),
            colors = appTextFieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
        // Umbruch statt scrollender Reihe: bei Schrift 1,3 bleibt nichts verdeckt.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            HistoryZeitraum.entries.forEach { zeitraum ->
                AuswahlChip(zeitraum.anzeigename, uiState.filter.zeitraum == zeitraum, { onZeitraumChange(zeitraum) })
            }
            var menuExpanded by remember { mutableStateOf(false) }
            val currentLabel = uiState.availableExercises
                .firstOrNull { it.id == uiState.filter.exerciseId }?.name ?: tr("Alle Übungen", "All exercises")
            Box {
                AuswahlChip(currentLabel, uiState.filter.exerciseId != null, { menuExpanded = true })
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(tr("Alle Übungen", "All exercises")) },
                        onClick = { menuExpanded = false; onExerciseFilterChange(null) },
                    )
                    uiState.availableExercises.forEach { exercise ->
                        DropdownMenuItem(
                            text = { Text(exercise.name) },
                            onClick = { menuExpanded = false; onExerciseFilterChange(exercise.id) },
                        )
                    }
                }
            }
        }
    }
}

/** Monatsgruppen ohne Karten: Monatskopf (22) mit Summe, darunter Zeilen; 32 dp zwischen den Monaten. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun HistoryListe(
    uiState: HistoryListUiState.Success,
    onOpenSession: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onOpenAktivitaet: (Aktivitaet) -> Unit,
) {
    val aktiv = rememberAnimationenAktiv()
    val istGlas = MaterialTheme.extendedColors.istGlas
    LazyColumn(
        contentPadding = PaddingValues(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = Dimens.SpaceM, bottom = Dimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
    ) {
        uiState.months.forEachIndexed { index, monat ->
            // Ein klebender Kopf braucht eine deckende Fläche; auf dem Glas-Hintergrund wäre sie als Kasten sichtbar.
            if (istGlas) {
                item(key = "monat-${monat.monat}") { MonatsKopf(monat, index == 0, Color.Transparent) }
            } else {
                stickyHeader(key = "monat-${monat.monat}") { MonatsKopf(monat, index == 0, MaterialTheme.colorScheme.background) }
            }
            items(
                monat.eintraege,
                key = { if (it is HistoryAktivitaet) "a${it.aktivitaet.id}" else "s${(it as HistorySessionSummary).session.id}" },
            ) { eintrag ->
                when (eintrag) {
                    is HistorySessionSummary -> HistoryZeile(
                        summary = eintrag,
                        selectionMode = uiState.selectionMode,
                        ausgewaehlt = eintrag.session.id in uiState.selectedIds,
                        onOpenSession = onOpenSession,
                        onToggleSelection = onToggleSelection,
                        modifier = animiertesElement(aktiv),
                    )
                    is HistoryAktivitaet -> AktivitaetZeile(
                        eintrag = eintrag,
                        selectionMode = uiState.selectionMode,
                        onOpen = onOpenAktivitaet,
                        modifier = animiertesElement(aktiv),
                    )
                }
            }
        }
    }
}

/** Eine eingetragene Aktivität: gleiche Spalten wie ein Training, Antippen öffnet Bearbeiten/Löschen. */
@Composable
private fun AktivitaetZeile(
    eintrag: HistoryAktivitaet,
    selectionMode: Boolean,
    onOpen: (Aktivitaet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val aktivitaet = eintrag.aktivitaet
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(enabled = !selectionMode, onClickLabel = tr("Aktivität bearbeiten", "Edit activity")) { onOpen(aktivitaet) }
            .padding(vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        // Im Auswahlmodus bleibt die Spalte der Auswahlpunkte frei, damit die Zeilen fluchten.
        if (selectionMode) Spacer(Modifier.width(24.dp))
        Column(modifier = Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(aktivitaet.datum.toWeekday().kurzform, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(aktivitaet.datum.dayOfMonth.toString(), style = MaterialTheme.typography.numberMedium, color = colors.onSurface)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            Text(aktivitaet.sportart.anzeigename, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(
                listOfNotNull(tr("${aktivitaet.minuten} Min.", "${aktivitaet.minuten} min"), aktivitaet.distanzKm?.let { "${it.formatKg()} km" }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                eintrag.kcal?.let { "${if (aktivitaet.kcal == null) "≈ " else ""}${it.formatTausend()}" } ?: "–",
                style = MaterialTheme.typography.numberSmall,
                color = colors.onSurface,
            )
            Text("kcal", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryZeile(
    summary: HistorySessionSummary,
    selectionMode: Boolean,
    ausgewaehlt: Boolean,
    onOpenSession: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = summary.session.id
    val datum = summary.session.startZeit.atZone(ZoneId.systemDefault()).toLocalDate()
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .semantics { if (selectionMode) selected = ausgewaehlt }
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelection(id) else onOpenSession(id) },
                onLongClick = { onToggleSelection(id) },
                onLongClickLabel = tr("Zum Löschen auswählen", "Select for deletion"),
            )
            .padding(vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        if (selectionMode) AuswahlPunkt(ausgewaehlt, Modifier.padding(top = Dimens.SpaceXxs))
        Column(modifier = Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(datum.toWeekday().kurzform, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(
                datum.dayOfMonth.toString(),
                style = MaterialTheme.typography.numberMedium,
                color = colors.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            Text(
                summary.session.planName?.let(::planText) ?: tr("Freies Training", "Quick workout"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Text(
                listOfNotNull(
                    summary.session.dauerSekunden?.let { formatDuration(it) } ?: "–",
                    summary.setCount.saetzeText(),
                    if (summary.rekorde > 0) (if (summary.rekorde == 1) tr("1 Rekord", "1 record") else tr("${summary.rekorde} Rekorde", "${summary.rekorde} records")) else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (summary.exerciseNames.isNotEmpty()) {
                Text(
                    summary.exerciseNames.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(summary.volume.formatVolumen(), style = MaterialTheme.typography.numberSmall, color = colors.onSurface)
            Text("kg", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonatsKopf(monat: HistoryMonth, erster: Boolean, grund: Color) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(grund)
            .padding(top = if (erster) 0.dp else Dimens.SpaceL, bottom = Dimens.SpaceXs)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        Text(
            monatsFormat.format(monat.monat),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            listOfNotNull(
                if (monat.sessions.isNotEmpty()) "${monat.sessions.size.trainingsText()} · ${monat.volumen.formatVolumen()} kg" else null,
                monat.aktivitaeten.size.takeIf { it > 0 }?.let { tr("$it ${if (it == 1) "Aktivität" else "Aktivitäten"}", "$it ${if (it == 1) "activity" else "activities"}") },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}
