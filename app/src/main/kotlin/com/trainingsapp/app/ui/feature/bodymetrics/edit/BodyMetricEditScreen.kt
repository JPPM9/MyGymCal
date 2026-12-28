package com.trainingsapp.app.ui.feature.bodymetrics.edit

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.common.toGermanDate
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMetricEditScreen(
    uiState: BodyMetricEditUiState,
    onDatumChange: (LocalDate) -> Unit,
    onFormChange: ((BodyMetricEditForm) -> BodyMetricEditForm) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit,
) {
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
                    title = tr("Körperdaten-Eintrag", "Body data entry"),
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
                AppSecondaryButton(
                    text = form.datum.toGermanDate(),
                    icon = AppIcons.CalendarToday,
                    onClick = { showDatePicker = true },
                )
                if (uiState.hinweisVorhandenerEintrag) {
                    Text(
                        tr("Für dieses Datum existiert bereits ein Eintrag — er wird beim Speichern aktualisiert.", "There is already an entry for this date. Saving updates it."),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(form.gewicht, { onFormChange { f -> f.copy(gewicht = it) } }, tr("Gewicht (kg)", "Weight (kg)"), Modifier.weight(1f), fieldColors)
                    NumberField(form.koerperfett, { onFormChange { f -> f.copy(koerperfett = it) } }, tr("Körperfett (%)", "Body fat (%)"), Modifier.weight(1f), fieldColors)
                }
                NumberField(form.muskelmasse, { onFormChange { f -> f.copy(muskelmasse = it) } }, tr("Muskelmasse (kg)", "Muscle mass (kg)"), Modifier.fillMaxWidth(), fieldColors)

                FormLabel(tr("UMFÄNGE (CM)", "MEASUREMENTS (CM)"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(form.bauchumfang, { onFormChange { f -> f.copy(bauchumfang = it) } }, tr("Bauch", "Waist"), Modifier.weight(1f), fieldColors)
                    NumberField(form.brustumfang, { onFormChange { f -> f.copy(brustumfang = it) } }, tr("Brust", "Chest"), Modifier.weight(1f), fieldColors)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(form.armumfang, { onFormChange { f -> f.copy(armumfang = it) } }, tr("Arme", "Arms"), Modifier.weight(1f), fieldColors)
                    NumberField(form.oberschenkelumfang, { onFormChange { f -> f.copy(oberschenkelumfang = it) } }, tr("Oberschenkel", "Thighs"), Modifier.weight(1f), fieldColors)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(form.wadenumfang, { onFormChange { f -> f.copy(wadenumfang = it) } }, tr("Waden", "Calves"), Modifier.weight(1f), fieldColors)
                    NumberField(form.hueftumfang, { onFormChange { f -> f.copy(hueftumfang = it) } }, tr("Hüfte", "Hips"), Modifier.weight(1f), fieldColors)
                }
                NumberField(form.schulterumfang, { onFormChange { f -> f.copy(schulterumfang = it) } }, tr("Schulter", "Shoulders"), Modifier.fillMaxWidth(), fieldColors)

                OutlinedTextField(
                    value = form.notizen,
                    onValueChange = { onFormChange { f -> f.copy(notizen = it) } },
                    label = { Text(tr("Notizen (optional)", "Notes (optional)")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusM),
                    colors = fieldColors,
                )

                uiState.fehler?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }

                if (!uiState.isNew) {
                    AppSecondaryButton(
                        text = tr("Eintrag löschen", "Delete entry"),
                        icon = AppIcons.Delete,
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = form.datum.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDatumChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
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
            title = tr("Eintrag löschen?", "Delete entry?"),
            text = tr("Dieser Körperdaten-Eintrag wird endgültig gelöscht.", "This body data entry will be deleted permanently."),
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

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    colors: androidx.compose.material3.TextFieldColors,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(Dimens.RadiusM),
        colors = colors,
    )
}
