package com.trainingsapp.app.ui.feature.locations

import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.Location

/** Vorlagen für das schnelle Anlegen — danach lässt sich jedes Gerät einzeln an- und abwählen. */
private val VORLAGEN = listOf(
    tr("Studio", "Gym") to setOf(Geraet.LANGHANTEL, Geraet.KURZHANTEL, Geraet.KABELZUG, Geraet.MASCHINE, Geraet.KOERPERGEWICHT),
    tr("Zuhause", "Home") to setOf(Geraet.KURZHANTEL, Geraet.BAND, Geraet.KOERPERGEWICHT),
    tr("Nur Körpergewicht", "Body weight only") to setOf(Geraet.KOERPERGEWICHT),
)

@Composable
fun LocationsRoute(
    onNavigateBack: () -> Unit,
    viewModel: LocationsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    LocationsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSpeichern = viewModel::speichern,
        onLoeschen = viewModel::loeschen,
        onAlsAktuellenWaehlen = viewModel::alsAktuellenWaehlen,
    )
}

@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    onNavigateBack: () -> Unit,
    onSpeichern: (id: Long, name: String, geraete: Set<Geraet>) -> Unit,
    onLoeschen: (Location) -> Unit,
    onAlsAktuellenWaehlen: (Long?) -> Unit,
) {
    var bearbeiten by remember { mutableStateOf<Location?>(null) }
    var neu by remember { mutableStateOf(false) }
    var loeschen by remember { mutableStateOf<Location?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { AppTopBar(title = tr("Orte", "Places"), onBack = onNavigateBack) },
    ) { padding ->
        if (!uiState.isLoading && uiState.orte.isEmpty()) {
            EmptyState(
                icon = AppIcons.Exercises,
                title = tr("Noch kein Ort", "No places yet"),
                description = tr("Lege fest, was dir im Studio oder zuhause zur Verfügung steht. Die App zeigt dann passende Übungen, schlägt Ersatz vor, wenn ein Gerät fehlt, und richtet Planvorschläge danach aus.", "Define what is available at the gym or at home. The app then shows matching exercises, suggests replacements when equipment is missing and adapts plan suggestions."),
                actionLabel = tr("Ort anlegen", "Create place"),
                onAction = { neu = true },
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                items(uiState.orte, key = { it.id }) { ort ->
                    OrtKarte(
                        ort = ort,
                        aktuell = ort.id == uiState.aktuellerOrtId,
                        onWaehlen = { onAlsAktuellenWaehlen(if (ort.id == uiState.aktuellerOrtId) null else ort.id) },
                        onBearbeiten = { bearbeiten = ort },
                        onLoeschen = { loeschen = ort },
                    )
                }
                item {
                    AppPrimaryButton(text = tr("Ort hinzufügen", "Add place"), onClick = { neu = true }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (neu || bearbeiten != null) {
        OrtDialog(
            ort = bearbeiten,
            onDismiss = { neu = false; bearbeiten = null },
            onSpeichern = { name, geraete ->
                onSpeichern(bearbeiten?.id ?: 0L, name, geraete)
                neu = false
                bearbeiten = null
            },
        )
    }
    loeschen?.let { ort ->
        ConfirmDeleteDialog(
            title = tr("„${ort.name}“ löschen?", "Delete “${ort.name}”?"),
            text = tr("Übungen, Pläne und Trainings bleiben unverändert — nur der Ort verschwindet.", "Exercises, plans and workouts stay unchanged. Only the place disappears."),
            onConfirm = { onLoeschen(ort); loeschen = null },
            onDismiss = { loeschen = null },
        )
    }
}

@Composable
private fun OrtKarte(ort: Location, aktuell: Boolean, onWaehlen: () -> Unit, onBearbeiten: () -> Unit, onLoeschen: () -> Unit) {
    var menue by remember { mutableStateOf(false) }
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onWaehlen, selected = aktuell) {
        Row(
            modifier = Modifier.padding(start = Dimens.SpaceM, top = Dimens.SpaceS, bottom = Dimens.SpaceS, end = Dimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (aktuell) tr("${ort.name} · aktuell", "${ort.name} · current") else ort.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    ort.geraete.sortedBy { it.ordinal }.joinToString(", ") { it.anzeigename }.ifEmpty { tr("Keine Geräte", "No equipment") },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                AppIconButton(onClick = { menue = true }) {
                    Icon(AppIcons.MoreVert, contentDescription = tr("Weitere Aktionen für ${ort.name}", "More actions for ${ort.name}"))
                }
                DropdownMenu(expanded = menue, onDismissRequest = { menue = false }) {
                    DropdownMenuItem(text = { Text(tr("Bearbeiten", "Edit")) }, onClick = { menue = false; onBearbeiten() })
                    DropdownMenuItem(text = { Text(tr("Löschen", "Delete")) }, onClick = { menue = false; onLoeschen() })
                }
            }
        }
    }
}

@Composable
private fun OrtDialog(ort: Location?, onDismiss: () -> Unit, onSpeichern: (String, Set<Geraet>) -> Unit) {
    var name by remember { mutableStateOf(ort?.name.orEmpty()) }
    var geraete by remember { mutableStateOf(ort?.geraete ?: emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (ort == null) tr("Ort anlegen", "Create place") else tr("Ort bearbeiten", "Edit place")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (ort == null) {
                    AppSectionLabel(tr("Vorlage", "Template"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VORLAGEN.forEach { (titel, vorlage) ->
                            AppFilterChip(
                                label = titel,
                                selected = geraete == vorlage,
                                onClick = {
                                    geraete = vorlage
                                    if (name.isBlank() && titel != tr("Nur Körpergewicht", "Body weight only")) name = titel
                                },
                            )
                        }
                    }
                }
                AppSectionLabel(tr("Geräte", "Equipment"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Geraet.entries.filter { it != Geraet.SONSTIGES }.forEach { geraet ->
                        AppFilterChip(
                            label = geraet.anzeigename,
                            selected = geraet in geraete,
                            onClick = { geraete = if (geraet in geraete) geraete - geraet else geraete + geraet },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSpeichern(name, geraete) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Abbrechen", "Cancel")) } },
    )
}
