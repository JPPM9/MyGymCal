package com.trainingsapp.app.ui.feature.plans.edit

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.domain.plans.umfang
import com.trainingsapp.app.domain.plans.DauerSchaetzer
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import com.trainingsapp.app.core.designsystem.theme.appFlaeche
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.Weekday
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditScreen(
    uiState: PlanEditUiState,
    availableExercises: List<Exercise>,
    onNameChange: (String) -> Unit,
    onBeschreibungChange: (String) -> Unit,
    onNotizenChange: (String) -> Unit,
    onWeekdayToggle: (Weekday) -> Unit,
    onRotationToggle: () -> Unit,
    onShowExercisePicker: (Boolean) -> Unit,
    onAddExercise: (Exercise) -> Unit,
    onRemoveExercise: (PlanExercise) -> Unit,
    onMoveExercise: (Long, Long) -> Unit,
    onZielSaetzeChange: (PlanExercise, String) -> Unit,
    onZielWiederholungenChange: (PlanExercise, String) -> Unit,
    onExerciseNotesChange: (PlanExercise, String) -> Unit,
    onPausenSekundenChange: (PlanExercise, String) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onToggleSelectedForSuperset: (PlanExercise) -> Unit,
    onConfirmSupersetGrouping: () -> Unit,
    onRemoveFromSuperset: (PlanExercise) -> Unit,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
    tempoFaktor: Double = 1.0,
    ort: Location? = null,
) {
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onNavigateBack()
    }

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState
        onMoveExercise(fromId, toId)
    }

    val fieldColors = emberFieldColors()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = if (uiState.isNew) tr("Plan anlegen", "Create plan") else tr("Plan bearbeiten", "Edit plan"),
                    onBack = onNavigateBack,
                    actions = {
                        AppIconButton(onClick = onSave, enabled = !uiState.isSaving) {
                            Icon(AppIcons.Check, contentDescription = tr("Speichern", "Save"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = onNameChange,
                        label = { Text("Name") },
                        isError = uiState.nameError != null,
                        supportingText = uiState.nameError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }
                item {
                    OutlinedTextField(
                        value = uiState.beschreibung,
                        onValueChange = onBeschreibungChange,
                        label = { Text(tr("Beschreibung (optional)", "Description (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }
                item {
                    Column {
                        SectionLabel(tr("Wochentage", "Days"))
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Weekday.entries.forEach { day ->
                                AppFilterChip(
                                    label = day.kurzform,
                                    selected = day in uiState.wochentage,
                                    onClick = { onWeekdayToggle(day) },
                                )
                            }
                            AppFilterChip(
                                label = "Rotation",
                                selected = uiState.inRotation,
                                onClick = onRotationToggle,
                            )
                        }
                        if (uiState.inRotation) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr("Statt fester Tage: Auf der Startseite steht der nächste Plan der Rotation, ", "Instead of fixed days: Home shows the next plan of the rotation, ") +
                                    tr("sortiert nach Namen (z. B. Ganzkörper A → B → C) und nach dem Letzten wieder von vorn.", "sorted by name (e.g. Full body A → B → C), then starting over."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = uiState.notizen,
                        onValueChange = onNotizenChange,
                        label = { Text(tr("Notizen (optional)", "Notes (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(tr("Übungen", "Exercises"), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            // Live-Schätzung, damit Sätze und Pausen gleich gegen die verfügbare Zeit abgewogen werden können.
                            if (uiState.exercises.isNotEmpty()) {
                                val umfang = uiState.exercises.map { it.umfang() }
                                Text(
                                    tr("≈ ${DauerSchaetzer.minuten(umfang, tempoFaktor)} Min. · ${umfang.sumOf { it.saetze }.saetzeText()}", "≈ ${DauerSchaetzer.minuten(umfang, tempoFaktor)} min · ${umfang.sumOf { it.saetze }.saetzeText()}"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        if (uiState.exercises.size >= 2) {
                            if (uiState.selectionModeActive) {
                                Row {
                                    TextButton(onClick = onToggleSelectionMode) {
                                        Text(tr("Abbrechen", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(
                                        onClick = onConfirmSupersetGrouping,
                                        enabled = uiState.selectedForSuperset.size >= 2,
                                    ) { Text(tr("Gruppieren", "Group"), color = MaterialTheme.colorScheme.onSurface) }
                                }
                            } else {
                                TextButton(onClick = onToggleSelectionMode) {
                                    Text(tr("Supersatz", "Superset"), color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                items(uiState.exercises, key = { it.id }) { planExercise ->
                    ReorderableItem(reorderableState, key = planExercise.id) { isDragging ->
                        val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp, label = "dragElevation")
                        PlanExerciseRow(
                            planExercise = planExercise,
                            wirdGezogen = isDragging,
                            selectionModeActive = uiState.selectionModeActive,
                            selected = planExercise.id in uiState.selectedForSuperset,
                            fieldColors = fieldColors,
                            onSelectToggle = { onToggleSelectedForSuperset(planExercise) },
                            onRemove = { onRemoveExercise(planExercise) },
                            onZielSaetzeChange = { onZielSaetzeChange(planExercise, it) },
                            onZielWiederholungenChange = { onZielWiederholungenChange(planExercise, it) },
                            onNotesChange = { onExerciseNotesChange(planExercise, it) },
                            onPausenSekundenChange = { onPausenSekundenChange(planExercise, it) },
                            onRemoveFromSuperset = { onRemoveFromSuperset(planExercise) },
                            modifier = Modifier.shadow(elevation),
                            dragHandle = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(),
                                ) {
                                    Icon(AppIcons.DragHandle, contentDescription = tr("Übung verschieben", "Move exercise"), tint = MaterialTheme.colorScheme.onSurface)
                                }
                            },
                        )
                    }
                }

                item {
                    AppSecondaryButton(
                        text = tr("Übung hinzufügen", "Add exercise"),
                        icon = AppIcons.Add,
                        onClick = { onShowExercisePicker(true) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (uiState.showExercisePicker) {
        ExercisePickerSheet(
            exercises = availableExercises,
            onDismiss = { onShowExercisePicker(false) },
            onExerciseSelected = onAddExercise,
            ort = ort,
        )
    }
}

@Composable
private fun emberFieldColors(): TextFieldColors = appTextFieldColors()

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun PlanExerciseRow(
    planExercise: PlanExercise,
    wirdGezogen: Boolean,
    selectionModeActive: Boolean,
    selected: Boolean,
    fieldColors: TextFieldColors,
    onSelectToggle: () -> Unit,
    onRemove: () -> Unit,
    onZielSaetzeChange: (String) -> Unit,
    onZielWiederholungenChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onPausenSekundenChange: (String) -> Unit,
    onRemoveFromSuperset: () -> Unit,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supersetColor = planExercise.supersatzGruppe?.let { gruppe ->
        MaterialTheme.extendedColors.chart.let { it[gruppe % it.size] }
    }
    val shape = RoundedCornerShape(Dimens.RadiusL)

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Beim Ziehen deckend, sonst scheint die Zeile darunter im Glas-Design durch.
            .appFlaeche(shape, if (wirdGezogen) SolidColor(MaterialTheme.extendedColors.flaecheDicht) else MaterialTheme.extendedColors.flaecheBrush),
    ) {
        if (supersetColor != null) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(supersetColor),
            )
        }
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (selectionModeActive) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { onSelectToggle() },
                        )
                    }
                    Text(
                        standardText(planExercise.exercise.name),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!selectionModeActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        dragHandle()
                        AppIconButton(onClick = onRemove) {
                            Icon(
                                AppIcons.Delete,
                                contentDescription = tr("Entfernen", "Remove"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            if (supersetColor != null && !selectionModeActive) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        AppIcons.Superset,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = supersetColor,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Supersatz", "Superset"), color = supersetColor, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onRemoveFromSuperset) {
                        Text(tr("Entfernen", "Remove"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (!selectionModeActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = planExercise.zielSaetze?.toString() ?: "",
                        onValueChange = onZielSaetzeChange,
                        label = { Text(tr("Sätze", "Sets")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                    OutlinedTextField(
                        value = planExercise.zielWiederholungen ?: "",
                        onValueChange = onZielWiederholungenChange,
                        label = { Text(if (planExercise.exercise.istZeitbasiert) tr("Sek.", "sec") else tr("Wdh.", "reps")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                    OutlinedTextField(
                        value = planExercise.pausenSekunden?.toString() ?: "",
                        onValueChange = onPausenSekundenChange,
                        label = { Text(tr("Pause (s)", "Rest (s)")) },
                        placeholder = { Text(tr("aus", "off")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }
                OutlinedTextField(
                    value = planExercise.notizen ?: "",
                    onValueChange = onNotesChange,
                    label = { Text(tr("Notiz zur Übung (optional)", "Note for the exercise (optional)")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(Dimens.RadiusM),
                    colors = fieldColors,
                )
            }
        }
    }
}
