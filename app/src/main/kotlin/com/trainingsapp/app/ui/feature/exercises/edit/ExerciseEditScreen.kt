package com.trainingsapp.app.ui.feature.exercises.edit

import com.trainingsapp.app.core.designsystem.component.UebungsBild
import androidx.compose.foundation.layout.size
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Geraet
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseEditScreen(
    uiState: ExerciseEditUiState,
    onNameChange: (String) -> Unit,
    onMuscleGroupChange: (MuscleGroup) -> Unit,
    onSubGroupChange: (String) -> Unit,
    onCategoryChange: (ExerciseCategory) -> Unit,
    onNotesChange: (String) -> Unit,
    onZeitbasiertChange: (Boolean) -> Unit,
    onGeraetChange: (Geraet?) -> Unit,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onNavigateBack()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = if (uiState.isNew) tr("Übung anlegen", "Create exercise") else tr("Übung bearbeiten", "Edit exercise"),
                onBack = onNavigateBack,
                actions = {
                    AppIconButton(onClick = onSave) {
                        Icon(AppIcons.Check, contentDescription = tr("Speichern", "Save"))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UebungsBild(
                uiState.name,
                uiState.katalogId,
                Modifier.align(Alignment.CenterHorizontally).size(220.dp),
                animiert = true,
                beschreibung = tr("Zeichnung der Ausführung", "Drawing of the movement"),
            )

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("Name") },
                isError = uiState.nameError != null,
                supportingText = uiState.nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Text(tr("Muskelgruppe", "Muscle group"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MuscleGroup.entries.forEach { group ->
                    FilterChip(
                        selected = uiState.muskelgruppe == group,
                        onClick = { onMuscleGroupChange(group) },
                        label = { Text(group.anzeigename) },
                    )
                }
            }

            OutlinedTextField(
                value = uiState.untergruppe,
                onValueChange = onSubGroupChange,
                label = { Text(tr("Untergruppe (optional)", "Subgroup (optional)")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Text(tr("Kategorie", "Category"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseCategory.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.kategorie == category,
                        onClick = { onCategoryChange(category) },
                        label = { Text(category.anzeigename) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = uiState.istZeitbasiert,
                        role = Role.Switch,
                        onValueChange = onZeitbasiertChange,
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Zeitbasiert", "Time based"))
                    Text(
                        tr("Für Halteübungen und Cardio, z. B. Plank oder Laufband: Sätze zählen Sekunden statt Wiederholungen.", "For holds and cardio such as plank or treadmill: sets count seconds instead of reps."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = uiState.istZeitbasiert, onCheckedChange = null)
            }

            Text(tr("Gerät", "Equipment"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.geraet == null,
                    onClick = { onGeraetChange(null) },
                    label = { Text(tr("Unbekannt", "Unknown")) },
                )
                Geraet.entries.forEach { geraet ->
                    FilterChip(
                        selected = uiState.geraet == geraet,
                        onClick = { onGeraetChange(geraet) },
                        label = { Text(geraet.anzeigename) },
                    )
                }
            }

            uiState.anleitung?.let { anleitung ->
                Text(tr("Anleitung (aus dem Katalog, englisch)", "Instructions (from the catalogue)"))
                Text(
                    anleitung,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = uiState.notizen,
                onValueChange = onNotesChange,
                label = { Text(tr("Notizen (optional)", "Notes (optional)")) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
        }
    }
}
