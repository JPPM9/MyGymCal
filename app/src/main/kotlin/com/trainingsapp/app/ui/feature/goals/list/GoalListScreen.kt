package com.trainingsapp.app.ui.feature.goals.list

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.AppProgressBar
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.EmptyState
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.Goal

@Composable
fun GoalListScreen(
    uiState: GoalListUiState,
    onAddGoal: () -> Unit,
    onEditGoal: (Long) -> Unit,
    onArchiveGoal: (Long) -> Unit,
    onDeleteGoal: (Goal) -> Unit,
    onNavigateBack: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Goal?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { AppTopBar(title = tr("Ziele", "Goals"), onBack = onNavigateBack) },
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.extendedColors.action, androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusL))
                        .clickable(onClick = onAddGoal),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Add, contentDescription = tr("Ziel hinzufügen", "Add goal"), tint = MaterialTheme.extendedColors.onAction)
                }
            },
        ) { padding ->
            when (uiState) {
                is GoalListUiState.Loading -> Unit
                is GoalListUiState.Success -> {
                    if (uiState.goals.isEmpty()) {
                        EmptyState(
                            icon = AppIcons.Goals,
                            title = tr("Noch keine Ziele", "No goals yet"),
                            description = tr("Setze dir ein Ziel, z. B. ein Zielgewicht oder eine Übungs-Bestleistung.", "Set yourself a goal, such as a target weight or a personal best."),
                            actionLabel = tr("Ziel anlegen", "Create goal"),
                            onAction = onAddGoal,
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(padding),
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.goals, key = { it.goal.id }) { item ->
                                GoalCard(
                                    item = item,
                                    onClick = { onEditGoal(item.goal.id) },
                                    onArchive = { onArchiveGoal(item.goal.id) },
                                    onDelete = { pendingDelete = item.goal },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { goal ->
        ConfirmDeleteDialog(
            title = tr("Ziel löschen?", "Delete goal?"),
            text = tr("\"${goal.titel}\" wird endgültig gelöscht.", "\"${goal.titel}\" will be deleted permanently."),
            onConfirm = {
                onDeleteGoal(goal)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun GoalCard(
    item: GoalWithProgress,
    onClick: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val progress = item.progress

    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.goal.titel, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (progress.istErreicht) {
                        Icon(AppIcons.Check, contentDescription = tr("Erreicht", "Reached"), tint = MaterialTheme.colorScheme.primary)
                    }
                    Box {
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
                                text = { Text(tr("Archivieren", "Archive")) },
                                onClick = { menuExpanded = false; onArchive() },
                                leadingIcon = { Icon(AppIcons.Archive, contentDescription = null) },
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
            Box(Modifier.padding(top = 10.dp)) {
                if (progress.aktuellerWert != null) {
                    Column {
                        Text(
                            tr("${progress.aktuellerWert.formatWert()} ${item.goal.einheit} von ", "${progress.aktuellerWert.formatWert()} ${item.goal.einheit} of ") +
                                "${item.goal.zielwert.formatWert()} ${item.goal.einheit}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Box(Modifier.padding(top = 8.dp)) {
                            AppProgressBar(
                                progress = (progress.fortschrittProzent ?: 0).coerceIn(0, 100) / 100f,
                            )
                        }
                    }
                } else {
                    Text(
                        tr("Noch keine Daten für den Fortschritt vorhanden", "No progress data yet"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private fun Double.formatWert(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()
