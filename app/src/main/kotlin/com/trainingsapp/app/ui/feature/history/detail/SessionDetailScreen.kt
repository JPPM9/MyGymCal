package com.trainingsapp.app.ui.feature.history.detail

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.filterDezimalEingabe
import com.trainingsapp.app.core.common.filterGanzzahlEingabe
import com.trainingsapp.app.domain.session.SatzEingabeRegeln
import com.trainingsapp.app.data.model.istZeitsatz
import androidx.compose.runtime.key
import com.trainingsapp.app.ui.feature.session.common.WischbareSatzZeile
import com.trainingsapp.app.domain.session.SatzAktion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import com.trainingsapp.app.ui.feature.session.common.AufwaermHinweis
import com.trainingsapp.app.domain.records.rekordText
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.domain.records.SessionRekord
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.LeerBlock
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.theme.animierteGroesse
import com.trainingsapp.app.core.designsystem.theme.animiertesElement
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import com.trainingsapp.app.domain.history.TrendRichtung
import com.trainingsapp.app.core.common.toGermanTime
import com.trainingsapp.app.data.model.kurzText
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.widthIn
import com.trainingsapp.app.core.designsystem.theme.Dimens
import androidx.compose.material3.MaterialTheme
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.common.formatKg
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.common.formatDuration
import com.trainingsapp.app.core.common.saetzeMitVerb
import com.trainingsapp.app.core.common.toGermanDateTime
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.totalVolume

@Composable
fun SessionDetailScreen(
    uiState: SessionDetailUiState,
    onNavigateBack: () -> Unit,
    onEditSet: (SetEntry) -> Unit,
    onDeleteSession: () -> Unit,
    satzAktion: SatzAktion? = null,
    onLoescheSatz: (SetEntry) -> Unit = {},
    onDupliziereSatz: (SetEntry) -> Unit = {},
    onSatzAktionRueckgaengig: () -> Unit = {},
    onClearSatzAktion: () -> Unit = {},
    onAlsAufwaermsaetze: (List<SetEntry>) -> Unit = {},
    onKeineAufwaermsaetze: (List<SetEntry>) -> Unit = {},
) {
    var editingSet by remember { mutableStateOf<SetEntry?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(satzAktion?.nummer) {
        val aktion = satzAktion ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val ergebnis = snackbarHostState.showSnackbar(
            message = aktion.text,
            actionLabel = tr("Rückgängig", "Undo"),
            duration = SnackbarDuration.Short,
        )
        if (ergebnis == SnackbarResult.ActionPerformed) onSatzAktionRueckgaengig() else onClearSatzAktion()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                AppTopBar(
                    title = (uiState as? SessionDetailUiState.Success)?.let { it.detail.session.planName?.let(::planText) ?: tr("Freies Training", "Quick workout") } ?: tr("Trainingseinheit", "Workout"),
                    onBack = onNavigateBack,
                    actions = {
                        if (uiState is SessionDetailUiState.Success) {
                            AppIconButton(onClick = { showDeleteDialog = true }) {
                                Icon(AppIcons.Delete, contentDescription = tr("Training löschen", "Delete workout"), tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    },
                )
            },
        ) { padding ->
            when (uiState) {
                is SessionDetailUiState.Loading -> Unit
                is SessionDetailUiState.NotFound -> LeerBlock(
                    titel = tr("Trainingseinheit nicht gefunden", "Workout not found"),
                    text = tr("Diese Trainingseinheit wurde gelöscht oder existiert nicht mehr.", "This workout was deleted or no longer exists."),
                    modifier = Modifier.padding(padding).padding(Dimens.ScreenPadding),
                )
                is SessionDetailUiState.Success -> {
                    val session = uiState.detail.session
                    val sets = uiState.detail.sets
                    // Reihenfolge wie trainiert: nach dem ersten Satz je Übung.
                    val setsByExercise = sets.sortedBy { it.timestamp }.groupBy { it.exerciseId }
                    val animAktiv = rememberAnimationenAktiv()

                    LazyColumn(
                        modifier = Modifier.padding(padding),
                        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXl),
                    ) {
                        item {
                            val dauer = session.dauerSekunden
                            ZahlBlock(
                                label = session.startZeit.toGermanDateTime(),
                                zahl = dauer?.let { formatDuration(it) } ?: "–",
                                einheit = null,
                                zahlStil = MaterialTheme.typography.numberHero,
                                kontext = dauer?.let { tr("${session.startZeit.toGermanTime()} bis ${session.startZeit.plusSeconds(it.toLong()).toGermanTime()} Uhr", "${session.startZeit.toGermanTime()} to ${session.startZeit.plusSeconds(it.toLong()).toGermanTime()}") },
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
                                ZahlBlock(
                                    label = tr("Volumen", "Volume"),
                                    zahl = sets.totalVolume().formatVolumen(),
                                    einheit = "kg",
                                    zahlStil = MaterialTheme.typography.displayMedium,
                                    kontext = tr("ohne Aufwärmsätze", "without warm-up sets"),
                                    modifier = Modifier.weight(1f),
                                )
                                ZahlBlock(
                                    label = tr("Sätze", "Sets"),
                                    zahl = "${sets.size}",
                                    einheit = null,
                                    zahlStil = MaterialTheme.typography.displayMedium,
                                    kontext = tr("in ${setsByExercise.size} ${if (setsByExercise.size == 1) "Übung" else "Übungen"}", "in ${setsByExercise.size} ${if (setsByExercise.size == 1) "exercise" else "exercises"}"),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (!session.notizen.isNullOrBlank()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                                    AppSectionLabel(tr("Notiz", "Note"))
                                    Text(session.notizen, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        if (uiState.rekorde.isNotEmpty()) {
                            item { RekordGruppe(uiState.rekorde) }
                        }
                        setsByExercise.values.forEach { saetze ->
                            item(key = saetze.first().exerciseId) {
                                UebungsBlock(
                                    exerciseName = standardText(saetze.first().exerciseName),
                                    sets = saetze,
                                    trends = uiState.trends,
                                    onEditSet = { editingSet = it },
                                    onLoescheSatz = onLoescheSatz.takeIf { sets.size > 1 },
                                    onDupliziereSatz = onDupliziereSatz,
                                    aufwaermVerdacht = uiState.aufwaermVerdacht[saetze.first().exerciseId].orEmpty(),
                                    onAlsAufwaermsaetze = onAlsAufwaermsaetze,
                                    onKeineAufwaermsaetze = onKeineAufwaermsaetze,
                                    modifier = animiertesElement(animAktiv).animierteGroesse(animAktiv),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && uiState is SessionDetailUiState.Success) {
        val detail = uiState.detail
        ConfirmDeleteDialog(
            title = tr("Training vom ${detail.session.startZeit.toGermanDateTime()} löschen?", "Delete workout from ${detail.session.startZeit.toGermanDateTime()}?"),
            text = tr("${detail.sets.size.saetzeMitVerb("wird", "werden")} entfernt. Statistiken, Rekorde und Erfolge ", "${detail.sets.size.saetzeMitVerb("will be", "will be")} removed. Statistics, records and achievements ") +
                tr("werden neu berechnet. Das lässt sich nicht rückgängig machen.", "are recalculated. This cannot be undone."),
            onConfirm = {
                showDeleteDialog = false
                onDeleteSession()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    editingSet?.let { set ->
        EditSetDialog(
            set = set,
            onConfirm = {
                onEditSet(it)
                editingSet = null
            },
            onDismiss = { editingSet = null },
        )
    }
}

/** Die eine Tonfläche der Seite: Rekorde dieser Einheit als Zeilen. Kein `success` auf der Tonfläche. */
@Composable
private fun RekordGruppe(rekorde: List<SessionRekord>) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceL), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            AppSectionLabel(tr("Rekorde in dieser Einheit", "Records in this workout"))
            rekorde.forEach { rekord ->
                rekord.gewichtKg?.let { KvZeile(tr("↑ ${standardText(rekord.exerciseName)} · Höchstgewicht", "↑ ${standardText(rekord.exerciseName)} · top weight"), "${it.formatKg()} kg") }
                rekord.staerksterSatz?.let { KvZeile(tr("↑ ${standardText(rekord.exerciseName)} · Stärkster Satz", "↑ ${standardText(rekord.exerciseName)} · strongest set"), it.rekordText()) }
            }
        }
    }
}

/** Übung ohne Karte: Name und Satzanzahl, darunter die Satzzeilen. */
@Composable
private fun UebungsBlock(
    exerciseName: String,
    sets: List<SetEntry>,
    trends: Map<Long, SatzTrend>,
    onEditSet: (SetEntry) -> Unit,
    onLoescheSatz: ((SetEntry) -> Unit)?,
    onDupliziereSatz: (SetEntry) -> Unit,
    aufwaermVerdacht: List<SetEntry>,
    onAlsAufwaermsaetze: (List<SetEntry>) -> Unit,
    onKeineAufwaermsaetze: (List<SetEntry>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
            Text(
                exerciseName,
                color = colors.onSurface,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(
                if (sets.size == 1) tr("1 Satz", "1 set") else tr("${sets.size} Sätze", "${sets.size} sets"),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        sets.sortedWith(compareBy({ it.satzNummer }, { it.timestamp })).forEach { set ->
            key(set.id) {
                WischbareSatzZeile(
                    onLoeschen = onLoescheSatz?.let { loeschen -> { loeschen(set) } },
                    onDuplizieren = { onDupliziereSatz(set) },
                ) {
                    DetailSatzZeile(set = set, trend = trends[set.id], onClick = { onEditSet(set) })
                }
            }
        }
        if (aufwaermVerdacht.isNotEmpty()) {
            Spacer(Modifier.height(Dimens.SpaceXs))
            AufwaermHinweis(
                saetze = aufwaermVerdacht,
                onAufwaermsatz = { onAlsAufwaermsaetze(aufwaermVerdacht) },
                onNein = { onKeineAufwaermsaetze(aufwaermVerdacht) },
            )
        }
    }
}

/** Satzzeile `1fr auto auto`: Satzname, „Gewicht × Wdh.“ in Zahl-Schrift, Trend als Pfeil plus Wort; mindestens 48 dp. */
@Composable
private fun DetailSatzZeile(set: SetEntry, trend: SatzTrend?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ext = MaterialTheme.extendedColors
    val name = if (set.satzTyp == SatzTyp.AUFWAERMSATZ) tr("Aufwärmsatz", "Warm-up set") else tr("Satz ${set.satzNummer}", "Set ${set.satzNummer}")
    val werte = if (set.istZeitsatz) {
        set.kurzText()
    } else {
        "${set.gewichtKg.formatKg()} × ${set.wiederholungen}"
    }
    val details = buildList {
        if (set.satzTyp != SatzTyp.NORMAL && set.satzTyp != SatzTyp.AUFWAERMSATZ) add(set.satzTyp.anzeigename)
        set.rpe?.let { add("RPE ${it.formatKg()}") }
        set.rir?.let { add("RIR $it") }
    }.joinToString(" · ")
    val trendText = trend?.let {
        when (it.richtung) {
            TrendRichtung.HOCH -> tr("↑ besser", "↑ better")
            TrendRichtung.GLEICH -> tr("→ gleich", "→ same")
            TrendRichtung.RUNTER -> tr("↓ weniger", "↓ less")
        }
    }
    val beschreibung = buildString {
        append("$name: $werte")
        if (details.isNotEmpty()) append(", $details")
        trend?.let { append(", ${trendText?.drop(2)}"); if (it.hatUnterschied) append(" ${it.text}") }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(onClickLabel = tr("Satz bearbeiten", "Edit set"), onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = beschreibung },
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(werte, style = MaterialTheme.typography.numberSmall, color = colors.onSurface, softWrap = false)
        if (trend != null && trendText != null) {
            Text(
                trendText,
                style = MaterialTheme.typography.bodySmall,
                // success nur auf background (hier: Seitenfläche); „gleich“ und „weniger“ bleiben neutral.
                color = if (trend.richtung == TrendRichtung.HOCH) ext.success else colors.onSurfaceVariant,
                modifier = Modifier.widthIn(min = 72.dp),
            )
        }
    }
}

/** Satz bearbeiten (Historie und laufendes Training); mit [onLoeschen] zusätzlich „Satz löschen“. */
@Composable
internal fun EditSetDialog(
    set: SetEntry,
    onConfirm: (SetEntry) -> Unit,
    onDismiss: () -> Unit,
    onLoeschen: (() -> Unit)? = null,
) {
    var gewicht by remember { mutableStateOf(set.gewichtKg.formatKg()) }
    var wiederholungen by remember { mutableStateOf(set.wiederholungen.toString()) }
    var dauer by remember { mutableStateOf(set.dauerSekunden?.toString() ?: "") }
    val zeitsatz = set.istZeitsatz
    var rpe by remember { mutableStateOf(set.rpe?.formatKg() ?: "") }
    var rir by remember { mutableStateOf(set.rir?.toString() ?: "") }
    var satzTyp by remember { mutableStateOf(set.satzTyp) }

    val gewichtWert = SatzEingabeRegeln.gewicht(gewicht, zeitsatz)
    val wdhWert = if (zeitsatz) 0 else SatzEingabeRegeln.wiederholungen(wiederholungen)
    val dauerWert = if (zeitsatz) SatzEingabeRegeln.dauerSekunden(dauer) else null
    val rpeGueltig = SatzEingabeRegeln.rpeGueltig(rpe)
    val rirGueltig = SatzEingabeRegeln.rirGueltig(rir)
    val kannSpeichern = gewichtWert != null && wdhWert != null && (!zeitsatz || dauerWert != null) && rpeGueltig && rirGueltig

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Satz ${set.satzNummer} bearbeiten", "Edit set ${set.satzNummer}")) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gewicht,
                        onValueChange = { gewicht = filterDezimalEingabe(it) },
                        label = { Text(if (zeitsatz) tr("Zusatz kg", "Extra kg") else "kg") },
                        isError = gewicht.isNotBlank() && gewichtWert == null,
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    if (zeitsatz) {
                        OutlinedTextField(
                            value = dauer,
                            onValueChange = { dauer = filterGanzzahlEingabe(it, 5) },
                            label = { Text(tr("Sek.", "sec")) },
                            isError = dauer.isNotBlank() && dauerWert == null,
                            modifier = Modifier.width(90.dp),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    } else {
                        OutlinedTextField(
                            value = wiederholungen,
                            onValueChange = { wiederholungen = filterGanzzahlEingabe(it, 3) },
                            label = { Text(tr("Wdh.", "reps")) },
                            isError = wiederholungen.isNotBlank() && wdhWert == null,
                            modifier = Modifier.width(90.dp),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rpe,
                        onValueChange = { rpe = filterDezimalEingabe(it, 4) },
                        label = { Text("RPE (optional)") },
                        isError = !rpeGueltig,
                        modifier = Modifier.width(140.dp),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(
                        value = rir,
                        onValueChange = { rir = filterGanzzahlEingabe(it, 2) },
                        label = { Text("RIR (optional)") },
                        isError = !rirGueltig,
                        modifier = Modifier.width(140.dp),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SatzTyp.Sondertypen.forEach { typ ->
                        FilterChip(
                            selected = satzTyp == typ,
                            onClick = { satzTyp = satzTyp.umschaltenAuf(typ) },
                            label = { Text(typ.anzeigename) },
                        )
                    }
                }
                if (onLoeschen != null) {
                    TextButton(onClick = onLoeschen, modifier = Modifier.heightIn(min = Dimens.TouchTarget)) { Text(tr("Satz löschen", "Delete set")) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val geprueft = SatzEingabeRegeln.pruefe(gewicht, wiederholungen, dauer, rpe, rir, zeitsatz) ?: return@TextButton
                    onConfirm(
                        set.copy(
                            gewichtKg = geprueft.gewichtKg,
                            wiederholungen = geprueft.wiederholungen,
                            dauerSekunden = geprueft.dauerSekunden ?: set.dauerSekunden,
                            rpe = geprueft.rpe,
                            rir = geprueft.rir,
                            satzTyp = satzTyp,
                        ),
                    )
                },
                enabled = kannSpeichern,
            ) { Text(tr("Speichern", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Abbrechen", "Cancel")) }
        },
    )
}

