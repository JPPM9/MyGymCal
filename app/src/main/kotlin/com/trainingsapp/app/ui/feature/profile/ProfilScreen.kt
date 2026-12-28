package com.trainingsapp.app.ui.feature.profile

import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppGruppe
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.Avatar
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.NavZeile
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.preferences.PROFIL_NAME_MAX
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun ProfilRoute(
    onNavigateBack: () -> Unit,
    onOpenLiga: () -> Unit,
    onOpenTrainingProfile: () -> Unit,
    onOpenKoerperdaten: () -> Unit,
    onOpenZiele: () -> Unit,
    onOpenKalorien: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProfilViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    var nameBearbeiten by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(title = tr("Profil", "Profile"), onBack = onNavigateBack) {
                AppIconButton(onClick = onOpenSettings) { Icon(AppIcons.Settings, contentDescription = tr("Einstellungen", "Settings")) }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
        ) {
            Kopf(uiState, onNameBearbeiten = { nameBearbeiten = true })
            LevelUndZahlen(uiState, onOpenLiga)
            Koerperwerte(uiState)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    NavZeile(tr("Trainingsprofil", "Training profile"), tr("Ziel, Häufigkeit, Zeit und Ausrüstung", "Goal, frequency, time and equipment"), AppIcons.Exercises, onOpenTrainingProfile)
                    NavZeile(tr("Körperdaten", "Body data"), tr("Gewicht und Maße im Verlauf", "Weight and measurements over time"), AppIcons.BodyMetrics, onOpenKoerperdaten)
                    NavZeile(tr("Ziele", "Goals"), tr("Worauf du hinarbeitest", "What you are working towards"), AppIcons.Goals, onOpenZiele)
                    NavZeile(tr("Kalorien", "Calories"), tr("Tagebuch, Statistik und Rechner", "Diary, statistics and calculator"), AppIcons.Calories, onOpenKalorien)
                }
            }
        }
    }
    if (nameBearbeiten) {
        NameDialog(
            name = uiState.name,
            onSpeichern = {
                viewModel.speichereName(it)
                nameBearbeiten = false
            },
            onAbbrechen = { nameBearbeiten = false },
        )
    }
}

@Composable
private fun Kopf(uiState: ProfilUiState, onNameBearbeiten: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM), verticalAlignment = Alignment.CenterVertically) {
        Avatar(uiState.name, 72.dp)
        Column(Modifier.weight(1f)) {
            Text(
                uiState.name.ifEmpty { tr("Wie heißt du?", "What is your name?") },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            uiState.dabeiSeit?.let {
                Text(
                    tr("Dabei seit ${it.format(DateTimeFormatter.ofPattern("d. MMMM yyyy", Sprache.locale))}", "Here since ${it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Sprache.locale))}"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextAktion(if (uiState.name.isEmpty()) tr("Namen eintragen", "Enter name") else tr("Namen ändern", "Change name"), onClick = onNameBearbeiten)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelUndZahlen(uiState: ProfilUiState, onOpenLiga: () -> Unit) {
    val motivation = uiState.motivation ?: return
    val f = motivation.fortschritt
    AppGruppe(Dimens.SpaceS) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Level ${f.level} · ${f.name}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextAktion(tr("Liga", "League"), onClick = onOpenLiga)
        }
        AppBalken(f.anteil)
        Text(
            tr("${f.xpBisNaechstes.formatTausend()} XP bis Level ${f.level + 1}", "${f.xpBisNaechstes.formatTausend()} XP to level ${f.level + 1}"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            ZahlBlock(tr("Trainings", "Workouts"), "${uiState.anzahlTrainings}", null, MaterialTheme.typography.displaySmall)
            val serie = motivation.serie.aktuell
            ZahlBlock(tr("Serie", "Streak"), "$serie", if (serie == 1) tr("Woche", "week") else tr("Wochen", "weeks"), MaterialTheme.typography.displaySmall)
            ZahlBlock(tr("Punkte", "Points"), f.xp.formatTausend(), "XP", MaterialTheme.typography.displaySmall)
        }
    }
}

@Composable
private fun Koerperwerte(uiState: ProfilUiState) {
    val werte = listOfNotNull(
        uiState.gewichtKg?.let { tr("Gewicht", "Weight") to "${it.formatKg()} kg" },
        uiState.koerper?.zielgewichtKg?.let { tr("Zielgewicht", "Target weight") to "${it.formatKg()} kg" },
        uiState.koerper?.koerpergroesseCm?.let { tr("Größe", "Height") to "${it.roundToInt()} cm" },
        uiState.koerper?.alterJahre?.let { tr("Alter", "Age") to tr("$it Jahre", "$it years") },
    )
    if (werte.isEmpty()) return
    AppGruppe(Dimens.SpaceXs) {
        AppSectionLabel(tr("Über dich", "About you"))
        werte.forEach { (name, wert) -> KvZeile(name, wert) }
    }
}

@Composable
private fun NameDialog(name: String, onSpeichern: (String) -> Unit, onAbbrechen: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(tr("Dein Name", "Your name")) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(PROFIL_NAME_MAX) },
                label = { Text("Name") },
                supportingText = { Text(tr("Für die Begrüßung. Bleibt auf diesem Gerät und in deiner Sicherung.", "For the greeting. Stays on this device and in your backup.")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                colors = appTextFieldColors(),
            )
        },
        confirmButton = { TextButton(onClick = { onSpeichern(text) }) { Text(tr("Speichern", "Save")) } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) } },
    )
}
