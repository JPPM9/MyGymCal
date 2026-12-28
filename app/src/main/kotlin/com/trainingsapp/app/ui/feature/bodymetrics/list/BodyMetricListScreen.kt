package com.trainingsapp.app.ui.feature.bodymetrics.list

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.common.formatKg
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.common.toGermanDate
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.ui.feature.bodymetrics.WeightTrendChart
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun BodyMetricListScreen(
    uiState: BodyMetricListUiState,
    onMetricSelected: (ChartMetric) -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (Long) -> Unit,
    onDeleteEntry: (BodyMetricEntry) -> Unit,
    onNavigateBack: () -> Unit,
    onRenphoFileSelected: (Uri) -> Unit,
    onConfirmRenphoImport: () -> Unit,
    onDismissRenphoImport: () -> Unit,
    onDismissRenphoError: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<BodyMetricEntry?>(null) }
    val renphoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onRenphoFileSelected)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AppTopBar(title = tr("Körperdaten", "Body data"), onBack = onNavigateBack) },
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.extendedColors.action, RoundedCornerShape(Dimens.RadiusL))
                        .clickable(onClick = onAddEntry),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Add, contentDescription = tr("Eintrag hinzufügen", "Add entry"), tint = MaterialTheme.extendedColors.onAction)
                }
            },
        ) { padding ->
            when (uiState) {
                is BodyMetricListUiState.Loading -> Unit
                is BodyMetricListUiState.Success -> {
                    if (uiState.entries.isEmpty()) {
                        EmptyState(
                            icon = AppIcons.BodyMetrics,
                            title = tr("Noch keine Körperdaten", "No body data yet"),
                            description = tr("Trage dein Gewicht, Körperfett oder deine Umfänge ein, um deinen Verlauf zu sehen.", "Enter your weight, body fat or measurements to see your trend."),
                            actionLabel = tr("Eintrag hinzufügen", "Add entry"),
                            onAction = onAddEntry,
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(padding),
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ChartMetric.entries.forEach { metric ->
                                                AppFilterChip(
                                                    label = metric.anzeigename,
                                                    selected = uiState.selectedMetric == metric,
                                                    onClick = { onMetricSelected(metric) },
                                                )
                                            }
                                        }
                                        Box(Modifier.height(12.dp))
                                        WeightTrendChart(
                                            points = uiState.entries.pointsFor(uiState.selectedMetric),
                                            lineColor = MaterialTheme.colorScheme.onSurface,
                                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            item {
                                AppSecondaryButton(
                                    text = tr("Renpho-Daten importieren", "Import Renpho data"),
                                    icon = AppIcons.Import,
                                    onClick = {
                                        renphoLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*"))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            items(uiState.entries.sortedByDescending { it.datum }, key = { it.id }) { entry ->
                                BodyMetricRow(
                                    entry = entry,
                                    onClick = { onEditEntry(entry.id) },
                                    onDelete = { pendingDelete = entry },
                                )
                            }
                        }
                    }

                    (uiState as? BodyMetricListUiState.Success)?.renphoParseResult?.let { result ->
                        AlertDialog(
                            onDismissRequest = onDismissRenphoImport,
                            title = { Text(tr("Renpho-Import", "Renpho import")) },
                            text = {
                                Column {
                                    Text(tr("${result.eintraege.size} Tag(e) werden importiert, ${result.uebersprungen} Zeile(n) übersprungen.", "${result.eintraege.size} day(s) will be imported, ${result.uebersprungen} row(s) skipped."))
                                    if (result.fehlerZeilen.isNotEmpty()) {
                                        Box(Modifier.height(8.dp))
                                        Text(tr("Gründe:", "Reasons:"), style = MaterialTheme.typography.titleSmall)
                                        result.fehlerZeilen.forEach { grund ->
                                            Text("• $grund", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Box(Modifier.height(8.dp))
                                    Text(
                                        tr("Hinweis: Gewicht, Körperfett und Muskelmasse werden an importierten Tagen überschrieben. Umfänge und Notizen bleiben.", "Note: weight, body fat and muscle mass are overwritten on imported days. Measurements and notes stay."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = onConfirmRenphoImport,
                                    enabled = result.eintraege.isNotEmpty(),
                                ) { Text(tr("Importieren", "Import")) }
                            },
                            dismissButton = {
                                TextButton(onClick = onDismissRenphoImport) { Text(tr("Abbrechen", "Cancel")) }
                            },
                        )
                    }

                    (uiState as? BodyMetricListUiState.Success)?.renphoFehler?.let { fehler ->
                        AlertDialog(
                            onDismissRequest = onDismissRenphoError,
                            title = { Text(tr("Import fehlgeschlagen", "Import failed")) },
                            text = { Text(fehler) },
                            confirmButton = {
                                TextButton(onClick = onDismissRenphoError) { Text("OK") }
                            },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = tr("Eintrag löschen?", "Delete entry?"),
            text = tr("Der Körperdaten-Eintrag vom ${entry.datum.toGermanDate()} wird endgültig gelöscht.", "The body data entry from ${entry.datum.toGermanDate()} will be deleted permanently."),
            onConfirm = {
                onDeleteEntry(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun BodyMetricRow(entry: BodyMetricEntry, onClick: () -> Unit, onDelete: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(entry.datum.toGermanDate(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(entry.summaryText(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            AppIconButton(onClick = onDelete) {
                Icon(AppIcons.Delete, contentDescription = tr("Löschen", "Delete"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun BodyMetricEntry.summaryText(): String {
    val teile = buildList {
        gewichtKg?.let { add("${it.formatKg()} kg") }
        koerperfettProzent?.let { add(tr("${it.formatKg()} % KFA", "${it.formatKg()} % body fat")) }
        muskelmasseKg?.let { add(tr("${it.formatKg()} kg Muskelmasse", "${it.formatKg()} kg muscle mass")) }
    }
    return teile.joinToString(" · ").ifBlank { tr("Nur Umfänge erfasst", "Measurements only") }
}
