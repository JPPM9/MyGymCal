package com.trainingsapp.app.ui.feature.exercises.list

import com.trainingsapp.app.core.designsystem.component.UebungsBild
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.animiertesElement
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseListScreen(
    uiState: ExerciseListUiState,
    onSearchQueryChange: (String) -> Unit,
    onMuscleGroupFilterChange: (MuscleGroup?) -> Unit,
    onNurAmOrtChange: () -> Unit,
    onAddExercise: () -> Unit,
    onOpenKatalog: () -> Unit,
    onEditExercise: (Long) -> Unit,
    onDeleteExercise: (Exercise, (archived: Boolean) -> Unit) -> Unit,
    umschalter: @Composable () -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<Exercise?>(null) }
    val animAktiv = rememberAnimationenAktiv()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(
                        title = tr("Übungen", "Exercises"),
                        actions = {
                            AppFilterChip(
                                label = tr("Aus Katalog", "From catalogue"),
                                selected = false,
                                onClick = onOpenKatalog,
                                modifier = Modifier.padding(end = 12.dp),
                            )
                        },
                    )
                    // In der Kopfleiste statt in der Liste: auch bei leerer Übungsliste muss der Umschalter erreichbar bleiben.
                    Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) { umschalter() }
                }
            },
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusL))
                        .background(MaterialTheme.extendedColors.action)
                        .clickable(onClick = onAddExercise),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Add, contentDescription = tr("Übung hinzufügen", "Add exercise"), tint = MaterialTheme.extendedColors.onAction)
                }
            },
        ) { padding ->
            when (uiState) {
                is ExerciseListUiState.Loading -> Unit
                is ExerciseListUiState.Success -> {
                    Column(modifier = Modifier.padding(padding)) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp),
                            placeholder = { Text(tr("Übung suchen …", "Search exercises …"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                            singleLine = true,
                            shape = pillenForm,
                            colors = appTextFieldColors(),
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                        ) {
                            if (uiState.ort != null) {
                                item {
                                    AppFilterChip(
                                        label = tr("Nur: ${uiState.ort.name}", "Only: ${uiState.ort.name}"),
                                        selected = uiState.nurAmOrt,
                                        onClick = onNurAmOrtChange,
                                    )
                                }
                            }
                            item {
                                AppFilterChip(
                                    label = tr("Alle", "All"),
                                    selected = uiState.selectedMuscleGroup == null,
                                    onClick = { onMuscleGroupFilterChange(null) },
                                )
                            }
                            items(MuscleGroup.entries) { group ->
                                AppFilterChip(
                                    label = group.anzeigename,
                                    selected = uiState.selectedMuscleGroup == group,
                                    onClick = { onMuscleGroupFilterChange(group) },
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        val filterAktiv = uiState.searchQuery.isNotBlank() || uiState.selectedMuscleGroup != null || uiState.nurAmOrt
                        if (uiState.exercises.isEmpty() && filterAktiv) {
                            EmptyState(
                                icon = AppIcons.Search,
                                title = tr("Keine Treffer", "No results"),
                                description = tr("Keine Übung passt zu Suche und Muskelgruppe", "No exercise matches the search and muscle group"),
                                actionLabel = tr("Filter zurücksetzen", "Reset filters"),
                                onAction = {
                                    onSearchQueryChange("")
                                    onMuscleGroupFilterChange(null)
                                    if (uiState.nurAmOrt) onNurAmOrtChange()
                                },
                            )
                        } else if (uiState.exercises.isEmpty()) {
                            EmptyState(
                                icon = AppIcons.Exercises,
                                title = tr("Noch keine Übungen", "No exercises yet"),
                                description = tr("Leg deine erste Übung an — oder hol dir den Standard-Katalog über die Einstellungen.", "Create your first exercise, or get the standard catalogue in the settings."),
                                actionLabel = tr("Übung anlegen", "Create exercise"),
                                onAction = onAddExercise,
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(uiState.exercises, key = { it.id }) { exercise ->
                                    ExerciseRow(
                                        exercise = exercise,
                                        onClick = { onEditExercise(exercise.id) },
                                        onEdit = { onEditExercise(exercise.id) },
                                        onDelete = { pendingDelete = exercise },
                                        modifier = animiertesElement(animAktiv),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { exercise ->
        ConfirmDeleteDialog(
            title = tr("Übung löschen?", "Delete exercise?"),
            text = tr("\"${standardText(exercise.name)}\" wirklich löschen? Falls sie bereits in Plänen oder deiner Historie ", "Really delete \"${standardText(exercise.name)}\"? If it is already used in plans or your history, ") +
                tr("verwendet wird, wird sie stattdessen archiviert und aus Auswahllisten ausgeblendet.", "it is archived instead and hidden from selection lists."),
            onConfirm = {
                onDeleteExercise(exercise) { }
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ExerciseRow(
    exercise: Exercise,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Dimens.RadiusM))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                UebungsBild(exercise.name, exercise.katalogId, Modifier.size(44.dp)) {
                    Icon(AppIcons.Exercises, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    standardText(exercise.name),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                // FlowRow: bei großer Schrift rutscht ein ganzes Tag in die nächste Zeile, statt mitten im Wort umzubrechen.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExerciseTag(exercise.muskelgruppe.anzeigename)
                    ExerciseTag(exercise.kategorie.anzeigename)
                }
            }
            Spacer(Modifier.width(8.dp))
            AppIconButton(onClick = onEdit) {
                Icon(AppIcons.Edit, contentDescription = tr("Bearbeiten", "Edit"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(6.dp))
            AppIconButton(onClick = onDelete) {
                Icon(AppIcons.Delete, contentDescription = tr("Löschen", "Delete"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ExerciseTag(text: String) {
    Box(
        modifier = Modifier
            .clip(pillenForm)
            .background(MaterialTheme.extendedColors.feld)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}
