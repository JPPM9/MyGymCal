package com.trainingsapp.app.ui.feature.goals.edit

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.ui.feature.plans.edit.ExercisePickerSheet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditScreen(
    uiState: GoalEditUiState,
    availableExercises: List<Exercise>,
    onTitelChange: (String) -> Unit,
    onTypChange: (GoalTyp) -> Unit,
    onZielwertChange: (String) -> Unit,
    onEinheitChange: (String) -> Unit,
    onExerciseChange: (Exercise) -> Unit,
    onRichtungChange: (GoalRichtung) -> Unit,
    onAktuellerWertManuellChange: (String) -> Unit,
    onZieldatumChange: (LocalDate?) -> Unit,
    onNotizenChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val form = uiState.form

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onNavigateBack()
    }

    val fieldColors = appTextFieldColors()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = if (uiState.isNew) tr("Ziel anlegen", "Create goal") else tr("Ziel bearbeiten", "Edit goal"),
                    onBack = onNavigateBack,
                    actions = {
                        AppIconButton(onClick = onSave) {
                            Icon(AppIcons.Check, contentDescription = tr("Speichern", "Save"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = form.titel,
                    onValueChange = onTitelChange,
                    label = { Text(tr("Titel (z. B. \"100 kg Bankdrücken\")", "Title (e.g. \"100 kg bench press\")")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusM),
                    colors = fieldColors,
                )

                FormLabel(tr("Art des Ziels", "Kind of goal"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalTyp.entries.forEach { typ ->
                        AppFilterChip(label = typ.anzeigename, selected = form.typ == typ, onClick = { onTypChange(typ) })
                    }
                }

                if (form.typ == GoalTyp.UEBUNGS_PR) {
                    AppSecondaryButton(
                        text = form.exercise?.name?.let(::standardText) ?: tr("Übung auswählen", "Choose exercise"),
                        onClick = { showExercisePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = form.zielwert,
                        onValueChange = onZielwertChange,
                        label = { Text(tr("Zielwert", "Target value")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                    OutlinedTextField(
                        value = form.einheit,
                        onValueChange = onEinheitChange,
                        label = { Text(tr("Einheit", "Unit")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }

                FormLabel(tr("Richtung", "Direction"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalRichtung.entries.forEach { richtung ->
                        AppFilterChip(
                            label = richtung.anzeigename,
                            selected = form.richtung == richtung,
                            onClick = { onRichtungChange(richtung) },
                        )
                    }
                }

                if (form.typ == GoalTyp.MANUELL) {
                    OutlinedTextField(
                        value = form.aktuellerWertManuell,
                        onValueChange = onAktuellerWertManuellChange,
                        label = { Text(tr("Aktueller Wert", "Current value")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusM),
                        colors = fieldColors,
                    )
                }

                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppSecondaryButton(
                        text = form.zieldatum?.toGermanDate() ?: tr("Kein Zieldatum", "No target date"),
                        icon = AppIcons.CalendarToday,
                        onClick = { showDatePicker = true },
                    )
                    if (form.zieldatum != null) {
                        AppIconButton(
                            onClick = { onZieldatumChange(null) },
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            Icon(AppIcons.Close, contentDescription = tr("Zieldatum entfernen", "Remove target date"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                OutlinedTextField(
                    value = form.notizen,
                    onValueChange = onNotizenChange,
                    label = { Text(tr("Notizen (optional)", "Notes (optional)")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusM),
                    colors = fieldColors,
                )

                uiState.fehler?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }

                if (!uiState.isNew) {
                    AppSecondaryButton(
                        text = tr("Ziel löschen", "Delete goal"),
                        icon = AppIcons.Delete,
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerSheet(
            exercises = availableExercises,
            onDismiss = { showExercisePicker = false },
            onExerciseSelected = {
                onExerciseChange(it)
                showExercisePicker = false
            },
        )
    }

    if (showDatePicker) {
        val initialMillis = (form.zieldatum ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onZieldatumChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(tr("Abbrechen", "Cancel")) } },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = tr("Ziel löschen?", "Delete goal?"),
            text = tr("\"${form.titel}\" wird endgültig gelöscht.", "\"${form.titel}\" will be deleted permanently."),
            onConfirm = {
                onDelete()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
    )
}
