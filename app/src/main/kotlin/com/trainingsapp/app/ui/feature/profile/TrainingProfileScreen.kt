package com.trainingsapp.app.ui.feature.profile

import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday

@Composable
fun TrainingProfileRoute(
    onNavigateBack: () -> Unit,
    onOpenSuggestions: () -> Unit,
    viewModel: TrainingProfileViewModel = hiltViewModel(),
) {
    val profil by viewModel.profil.collectAsState()
    TrainingProfileScreen(
        profil = profil,
        onNavigateBack = onNavigateBack,
        onOpenSuggestions = onOpenSuggestions,
        onZiel = viewModel::setZiel,
        onEinheiten = viewModel::setEinheiten,
        onErfahrung = viewModel::setErfahrung,
        onMinuten = viewModel::setMinuten,
        onAusruestung = viewModel::setAusruestung,
        onTag = viewModel::toggleTag,
        onFussballTag = viewModel::toggleFussballTag,
        onFokus = viewModel::toggleFokus,
    )
}

@Composable
fun TrainingProfileScreen(
    profil: TrainingProfile?,
    onNavigateBack: () -> Unit,
    onOpenSuggestions: () -> Unit,
    onZiel: (TrainingsZiel) -> Unit,
    onEinheiten: (Int) -> Unit,
    onErfahrung: (Trainingserfahrung) -> Unit,
    onMinuten: (Int) -> Unit,
    onAusruestung: (Ausruestung) -> Unit,
    onTag: (Weekday) -> Unit,
    onFussballTag: (Weekday) -> Unit,
    onFokus: (MuscleGroup) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { AppTopBar(title = tr("Trainingsprofil", "Training profile"), onBack = onNavigateBack) },
        bottomBar = {
            if (profil != null) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceS),
                ) {
                    if (!profil.istVollstaendig) {
                        Text(
                            tr("Für Vorschläge fehlen noch: ", "Still missing for suggestions: ") + fehlendeAngaben(profil).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = Dimens.SpaceXs),
                        )
                    }
                    AppPrimaryButton(
                        text = tr("Planvorschläge ansehen", "View plan suggestions"),
                        icon = AppIcons.Suggestions,
                        onClick = onOpenSuggestions,
                        enabled = profil.istVollstaendig,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { padding ->
        if (profil == null) return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceXs),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            Text(
                tr("Deine Angaben werden sofort gespeichert und nur für Planvorschläge genutzt.", "Your details are saved immediately and only used for plan suggestions."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val fussball = profil.ziel == TrainingsZiel.FUSSBALL_ATHLETIK
            Abschnitt(
                tr("Dein Ziel", "Your goal"),
                hinweis = tr("Krafttraining mit Athletik-Block am Anfang jeder Einheit und einer Lauf-Einheit pro Woche. Als Ernährungsziel ist „Recomp“ vorausgewählt, falls du noch keins gewählt hast.", "Strength training with an athletic block at the start of each workout and one run per week. “Recomp” is preselected as your nutrition goal if you have not chosen one.").takeIf { fussball },
            ) {
                TrainingsZiel.entries.forEach { ziel ->
                    AppFilterChip(ziel.anzeigename, profil.ziel == ziel, { onZiel(ziel) })
                }
            }
            if (fussball) {
                Abschnitt(
                    tr("Sporttage (Verein, Spiel)", "Sport days (club, match)"),
                    hinweis = tr("An diesen Tagen gibt es kein Krafttraining, und schwere Beineinheiten liegen nie am Tag davor.", "No strength training on these days, and heavy leg workouts never fall on the day before."),
                ) {
                    Weekday.entries.forEach { tag ->
                        AppFilterChip(tag.kurzform, tag in profil.fussballTage, { onFussballTag(tag) })
                    }
                }
            }
            Abschnitt(tr("Einheiten pro Woche", "Workouts per week")) {
                TrainingProfile.EINHEITEN_OPTIONEN.forEach { anzahl ->
                    AppFilterChip("$anzahl×", profil.einheitenProWoche == anzahl, { onEinheiten(anzahl) })
                }
            }
            Abschnitt(
                tr("Erfahrung", "Experience"),
                hinweis = profil.erfahrung?.let { tr("${it.anzeigename}: ${it.beschreibung} regelmäßiges Krafttraining", "${it.anzeigename}: ${it.beschreibung} of regular strength training") },
            ) {
                Trainingserfahrung.entries.forEach { erfahrung ->
                    AppFilterChip(erfahrung.anzeigename, profil.erfahrung == erfahrung, { onErfahrung(erfahrung) })
                }
            }
            Abschnitt(tr("Zeit pro Einheit", "Time per workout")) {
                TrainingProfile.MINUTEN_OPTIONEN.forEach { minuten ->
                    AppFilterChip(tr("$minuten Min.", "$minuten min"), profil.minutenProEinheit == minuten, { onMinuten(minuten) })
                }
            }
            Abschnitt(tr("Ausrüstung", "Equipment")) {
                Ausruestung.entries.forEach { ausruestung ->
                    AppFilterChip(ausruestung.anzeigename, profil.ausruestung == ausruestung, { onAusruestung(ausruestung) })
                }
            }
            Abschnitt(tr("Wunschtage (optional)", "Preferred days (optional)"), hinweis = tr("Ohne Auswahl verteilt die App die Einheiten gleichmäßig.", "If you select none, the app spreads the workouts evenly.")) {
                Weekday.entries.forEach { tag ->
                    AppFilterChip(tag.kurzform, tag in profil.bevorzugteTage, { onTag(tag) })
                }
            }
            Abschnitt(tr("Fokus (optional)", "Focus (optional)"), hinweis = tr("Diese Muskelgruppen bekommen zuerst zusätzliche Sätze — fehlen sie im Plan, kommt eine Übung dazu, soweit die Zeit reicht.", "These muscle groups get extra sets first. If they are missing in the plan, an exercise is added if time allows.")) {
                TrainingProfile.FOKUS_OPTIONEN.forEach { gruppe ->
                    AppFilterChip(gruppe.anzeigename, gruppe in profil.fokus, { onFokus(gruppe) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Abschnitt(titel: String, hinweis: String? = null, chips: @Composable () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            AppSectionLabel(titel, modifier = Modifier.semantics { heading() })
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            ) { chips() }
            hinweis?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun fehlendeAngaben(profil: TrainingProfile) = listOfNotNull(
    tr("Ziel", "Goal").takeIf { profil.ziel == null },
    tr("Einheiten", "Workouts").takeIf { profil.einheitenProWoche == null },
    tr("Erfahrung", "Experience").takeIf { profil.erfahrung == null },
    tr("Zeit", "Time").takeIf { profil.minutenProEinheit == null },
    tr("Ausrüstung", "Equipment").takeIf { profil.ausruestung == null },
)
