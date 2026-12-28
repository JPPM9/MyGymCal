package com.trainingsapp.app.ui.feature.plans.edit

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.ui.feature.session.active.UebungsAuswahlZeile
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.data.model.Exercise

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onExerciseSelected: (Exercise) -> Unit,
    /** Der gewählte Ort; mit ihm erscheint der Filter „Nur am Ort“. */
    ort: Location? = null,
    /** Zeile unter dem Titel (z. B. „Wird unter X eingefügt“) und bereits vorhandene Übungen („Schon im Training“). */
    untertitel: String? = null,
    vorhanden: Set<Long> = emptySet(),
) {
    var query by remember { mutableStateOf("") }
    var nurAmOrt by remember { mutableStateOf(false) }
    val filtered = remember(exercises, query, nurAmOrt, ort) {
        exercises.filter { (it.name.contains(query, ignoreCase = true) || standardText(it.name).contains(query, ignoreCase = true)) && (!nurAmOrt || ort == null || ort.erlaubt(it)) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(tr("Übung hinzufügen", "Add exercise"), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
            if (untertitel != null) {
                Text(untertitel, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Suchen …", "Search …"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                singleLine = true,
                shape = pillenForm,
                colors = appTextFieldColors(),
            )
            if (ort != null) {
                AuswahlChip(
                    text = tr("Nur am Ort ${ort.name}", "Only at ${ort.name}"),
                    aktiv = nurAmOrt,
                    onClick = { nurAmOrt = !nurAmOrt },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (filtered.isEmpty()) {
                Text(
                    tr("Keine Übungen gefunden", "No exercises found"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(filtered, key = { it.id }) { exercise ->
                        UebungsAuswahlZeile(exercise, schonImTraining = exercise.id in vorhanden, onClick = { onExerciseSelected(exercise) })
                    }
                }
            }
        }
    }
}
