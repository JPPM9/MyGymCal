package com.trainingsapp.app.ui.feature.plans.list

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.animiertesElement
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.TextAktion
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.TrainingPlan

@Composable
fun PlanListScreen(
    uiState: PlanListUiState,
    onAddPlan: (altePlaeneArchivieren: Boolean) -> Unit,
    onEditPlan: (Long) -> Unit,
    onDuplicatePlan: (Long) -> Unit,
    onDeletePlan: (TrainingPlan) -> Unit,
    onRestorePlan: (TrainingPlan) -> Unit,
    onStartSession: (TrainingPlan) -> Unit,
    onOpenSuggestions: () -> Unit,
    umschalter: @Composable () -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<TrainingPlan?>(null) }
    var ersetzenFrage by remember { mutableStateOf(false) }
    var archivOffen by rememberSaveable { mutableStateOf(false) }
    val aktive = (uiState as? PlanListUiState.Success)?.plans.orEmpty()
    val animAktiv = rememberAnimationenAktiv()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(
                        title = tr("Trainingspläne", "Training plans"),
                        actions = {
                            AppIconButton(onClick = onOpenSuggestions) {
                                Icon(AppIcons.Suggestions, contentDescription = tr("Planvorschläge", "Plan suggestions"))
                            }
                        },
                    )
                    // In der Kopfleiste statt in der Liste: auch bei leerer Planliste muss der Umschalter erreichbar bleiben.
                    Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) { umschalter() }
                }
            },
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.extendedColors.action, RoundedCornerShape(Dimens.RadiusL))
                        .clickable { if (aktive.isEmpty()) onAddPlan(false) else ersetzenFrage = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Add, contentDescription = tr("Trainingsplan anlegen", "Create training plan"), tint = MaterialTheme.extendedColors.onAction)
                }
            },
        ) { padding ->
            when (uiState) {
                is PlanListUiState.Loading -> Unit
                is PlanListUiState.Success -> {
                    if (uiState.plans.isEmpty() && uiState.archiviert.isEmpty()) {
                        EmptyState(
                            icon = AppIcons.Plans,
                            title = tr("Noch keine Trainingspläne", "No training plans yet"),
                            description = tr("Lass dir einen Plan passend zu Ziel, Zeit und Ausrüstung vorschlagen — ", "Get a plan that fits your goal, time and equipment, ") +
                                tr("oder lege über + einen eigenen an.", "or create your own with +."),
                            actionLabel = tr("Plan vorschlagen lassen", "Suggest a plan"),
                            onAction = onOpenSuggestions,
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(padding),
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.plans, key = { it.id }) { plan ->
                                PlanCard(
                                    plan = plan,
                                    exerciseCount = uiState.exerciseCounts[plan.id] ?: 0,
                                    dauerMinuten = uiState.dauerMinuten[plan.id],
                                    onClick = { onEditPlan(plan.id) },
                                    onStartSession = { onStartSession(plan) },
                                    onDuplicate = { onDuplicatePlan(plan.id) },
                                    onDelete = { pendingDelete = plan },
                                    modifier = animiertesElement(animAktiv),
                                )
                            }
                            if (uiState.archiviert.isNotEmpty()) {
                                item(key = "archiv") {
                                    ArchivKopf(anzahl = uiState.archiviert.size, offen = archivOffen, onClick = { archivOffen = !archivOffen })
                                }
                                if (archivOffen) {
                                    items(uiState.archiviert, key = { "archiv-${it.id}" }) { plan ->
                                        ArchivZeile(
                                            plan = plan,
                                            onWiederherstellen = { onRestorePlan(plan) },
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
    }

    if (ersetzenFrage) {
        PlaeneErsetzenDialog(
            anzahlAktive = aktive.size,
            onErsetzen = { ersetzenFrage = false; onAddPlan(true) },
            onBehalten = { ersetzenFrage = false; onAddPlan(false) },
            onAbbrechen = { ersetzenFrage = false },
        )
    }

    pendingDelete?.let { plan ->
        ConfirmDeleteDialog(
            title = tr("Trainingsplan löschen?", "Delete training plan?"),
            text = tr("\"${planText(plan.name)}\" wirklich löschen? Bereits absolvierte Trainingseinheiten bleiben in deiner Historie erhalten.", "Really delete \"${planText(plan.name)}\"? Completed workouts stay in your history."),
            onConfirm = {
                onDeletePlan(plan)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

/** Vor einem neuen Plan: alte archivieren (erst nach dem Speichern) oder zusätzlich behalten. Außerhalb tippen bricht ab. */
@Composable
fun PlaeneErsetzenDialog(anzahlAktive: Int, onErsetzen: () -> Unit, onBehalten: () -> Unit, onAbbrechen: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(tr("Bisherige Pläne ersetzen?", "Replace current plans?")) },
        text = {
            Text(
                (if (anzahlAktive == 1) tr("1 aktiver Plan wird archiviert.", "1 active plan will be archived.") else tr("$anzahlAktive aktive Pläne werden archiviert.", "$anzahlAktive active plans will be archived.")) +
                    tr(" Deine Trainings bleiben in der Historie.", " Your workouts stay in the history."),
            )
        },
        confirmButton = { TextButton(onClick = onErsetzen) { Text(tr("Ersetzen", "Replace")) } },
        dismissButton = { TextButton(onClick = onBehalten) { Text(tr("Zusätzlich behalten", "Keep them too")) } },
    )
}

@Composable
private fun ArchivKopf(anzahl: Int, offen: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(role = Role.Button, onClickLabel = if (offen) tr("Archiv einklappen", "Collapse archive") else tr("Archiv aufklappen", "Expand archive"), onClick = onClick)
            .padding(top = Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            tr("Archiviert ($anzahl)", "Archived ($anzahl)"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Icon(if (offen) AppIcons.ExpandLess else AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ArchivZeile(plan: TrainingPlan, onWiederherstellen: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(
            planText(plan.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextAktion(
            text = tr("Wiederherstellen", "Restore"),
            onClick = onWiederherstellen,
            modifier = Modifier.semantics { contentDescription = tr("${planText(plan.name)} wiederherstellen", "Restore ${planText(plan.name)}") },
        )
    }
}

@Composable
private fun PlanCard(
    plan: TrainingPlan,
    exerciseCount: Int,
    dauerMinuten: Int?,
    onClick: () -> Unit,
    onStartSession: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        planText(plan.name),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(
                            tr("$exerciseCount Übung${if (exerciseCount == 1) "" else "en"}", "$exerciseCount exercise${if (exerciseCount == 1) "" else "s"}"),
                            dauerMinuten?.takeIf { exerciseCount > 0 }?.let { tr("≈ $it Min.", "≈ $it min") },
                        ).joinToString(" · "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(Dimens.TouchTarget)
                            .background(MaterialTheme.extendedColors.action, pillenForm)
                            .clickable(onClick = onStartSession),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(AppIcons.Play, contentDescription = tr("Training starten", "Start workout"), tint = MaterialTheme.extendedColors.onAction)
                    }
                    Box(modifier = Modifier.padding(start = 6.dp)) {
                        AppIconButton(onClick = { menuExpanded = true }) {
                            Icon(AppIcons.MoreVert, contentDescription = tr("Weitere Aktionen", "More actions"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Bearbeiten", "Edit")) },
                                onClick = { menuExpanded = false; onClick() },
                                leadingIcon = { Icon(AppIcons.Edit, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Duplizieren", "Duplicate")) },
                                onClick = { menuExpanded = false; onDuplicate() },
                                leadingIcon = { Icon(AppIcons.Duplicate, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Löschen", "Delete")) },
                                onClick = { menuExpanded = false; onDelete() },
                                leadingIcon = { Icon(AppIcons.Delete, contentDescription = null) },
                            )
                        }
                    }
                }
            }
            if (!plan.beschreibung.isNullOrBlank()) {
                Text(
                    planText(plan.beschreibung),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 10.dp),
            ) {
                if (plan.inRotation) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondaryContainer, pillenForm)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text("Rotation", color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                } else if (plan.wochentage.isEmpty()) {
                    Text(tr("Kein fester Wochentag", "No fixed day"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    plan.wochentage.sortedBy { it.ordinal }.forEach { day ->
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.extendedColors.feld, pillenForm)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(day.kurzform, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
