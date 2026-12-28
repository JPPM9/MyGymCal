@file:OptIn(ExperimentalLayoutApi::class)

package com.trainingsapp.app.ui.feature.dashboard

import androidx.compose.ui.res.stringResource
import com.trainingsapp.app.R
import com.trainingsapp.app.core.designsystem.theme.LocalStil
import com.trainingsapp.app.core.designsystem.theme.FotoSchleier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Image
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import com.trainingsapp.app.core.designsystem.theme.Motion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import android.content.Context
import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.trainingsapp.app.core.designsystem.component.Avatar
import com.trainingsapp.app.core.designsystem.component.HauptPille
import com.trainingsapp.app.core.designsystem.theme.Auftritt
import com.trainingsapp.app.domain.profil.begruessung
import java.time.LocalTime
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.theme.appFlaeche
import com.trainingsapp.app.core.designsystem.component.AppGruppe
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.saetzeMitVerb
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.common.toGermanDateTime
import com.trainingsapp.app.core.common.toGermanTime
import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AuswahlPunkt
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.domain.motivation.Motivation
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

/** Ein Eintrag des Heute-Hero: Kopfzeile (nur beim ersten Plan des Tages bzw. der Rotation) und Plan. */
internal data class HeuteEintrag(val kopfzeile: String?, val plan: TrainingPlan)

/** Pläne mit festem Wochentag zuerst, darunter der nächste Plan der Rotation — jeweils mit eigener Kopfzeile. */
internal fun heuteEintraege(plans: List<TrainingPlan>, rotationNext: TrainingPlan?, heute: LocalDate): List<HeuteEintrag> {
    val wochentag = heute.toWeekday().anzeigename
    return plans.mapIndexed { index, plan -> HeuteEintrag(if (index == 0) tr("Heute · $wochentag", "Today · $wochentag") else null, plan) } +
        listOfNotNull(
            rotationNext?.takeIf { next -> plans.none { it.id == next.id } }
                ?.let { HeuteEintrag(tr("Als nächstes · Rotation", "Up next · rotation"), it) },
        )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    profilName: String,
    motivation: Motivation?,
    gegessenHeute: Int,
    zeigeProfilHinweis: Boolean,
    ortAuswahl: OrtAuswahl,
    onStartSession: (TrainingPlan) -> Unit,
    onResumeOpenSession: () -> Unit,
    onSaveOpenSession: () -> Unit,
    onDiscardOpenSession: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfil: () -> Unit,
    onOpenLiga: () -> Unit,
    onOpenWochenrueckblick: () -> Unit,
    onOpenPlaene: () -> Unit,
    onOrtWaehlen: (Long?) -> Unit,
    onOpenOrte: () -> Unit,
    onOpenTrainingProfile: () -> Unit,
    onDismissProfilHinweis: () -> Unit,
    onAktivitaetEintragen: () -> Unit,
) {
    val eintraege = heuteEintraege(uiState.todaysPlans, uiState.rotationNext, uiState.heute)
    val kannFortsetzen = uiState.openSession != null && !uiState.openSessionForgotten
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { DashboardTopBar(profilName, onOpenProfil, onOpenSettings) },
            bottomBar = {
                UntereAktion(
                    eintraege = eintraege,
                    fortsetzen = kannFortsetzen,
                    onResume = onResumeOpenSession,
                    onStartSession = onStartSession,
                    onOpenPlaene = onOpenPlaene,
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
            ) {
                item { Auftritt(0) { HeroGreeting(uiState.heute, profilName) } }
                uiState.openSession?.let { offen ->
                    item {
                        OpenSessionBlock(
                            offen = offen,
                            vergessen = uiState.openSessionForgotten,
                            heute = uiState.heute,
                            onSave = onSaveOpenSession,
                            onDiscard = onDiscardOpenSession,
                        )
                    }
                }
                item {
                    Auftritt(1) {
                        HeuteBlock(
                            eintraege = eintraege,
                            heute = uiState.heute,
                            ortAuswahl = ortAuswahl,
                            zeigeProfilHinweis = zeigeProfilHinweis,
                            onOrtWaehlen = onOrtWaehlen,
                            onOpenOrte = onOpenOrte,
                            onAktivitaetEintragen = onAktivitaetEintragen,
                            onOpenTrainingProfile = onOpenTrainingProfile,
                            onDismissProfilHinweis = onDismissProfilHinweis,
                        )
                    }
                }
                item {
                    Auftritt(2) {
                        DeineWocheBlock(
                            days = uiState.weekOverview,
                            today = uiState.heute,
                            einheiten = uiState.einheitenDieseWoche,
                            wochenziel = uiState.wochenziel,
                            motivation = motivation,
                            zeigeWochenrueckblick = uiState.zeigeWochenrueckblick,
                            onOpenWochenrueckblick = onOpenWochenrueckblick,
                        )
                    }
                }
                if (uiState.serieWochen > 0 || gegessenHeute > 0) {
                    item { Auftritt(3) { ZahlenBlock(uiState.serieWochen, gegessenHeute) } }
                }
                motivation?.let { item { Auftritt(4) { LevelBlock(it, onOpenLiga) } } }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(profilName: String, onOpenProfil: () -> Unit, onOpenSettings: () -> Unit) {
    AppTopBar(
        title = stringResource(R.string.app_name),
        actions = {
            AppIconButton(onClick = onOpenProfil, modifier = Modifier.semantics { contentDescription = tr("Profil", "Profile") }) {
                Avatar(profilName, 32.dp, Modifier.clearAndSetSemantics {})
            }
            AppIconButton(onClick = onOpenSettings) {
                Icon(AppIcons.Settings, contentDescription = tr("Einstellungen", "Settings"))
            }
        },
    )
}

/** Kopf der Startseite: Gruß zur Tageszeit, darüber Datum und Kalenderwoche. */
@Composable
private fun HeroGreeting(heute: LocalDate, name: String) {
    Column {
        Text(
            heute.format(DateTimeFormatter.ofPattern(tr("EEEE, d. MMMM", "EEEE, d MMMM"), Sprache.locale)) +
                tr(" · KW ${heute.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}", " · week ${heute.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
        )
        Text(
            begruessung(LocalTime.now().hour, name),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Heute-Bereich: die eine Hero-Fläche, darunter Ort-Chip, „Aktivität eintragen“ und ggf. einmaliger Profil-Hinweis. */
@Composable
private fun HeuteBlock(
    eintraege: List<HeuteEintrag>,
    heute: LocalDate,
    ortAuswahl: OrtAuswahl,
    zeigeProfilHinweis: Boolean,
    onOrtWaehlen: (Long?) -> Unit,
    onOpenOrte: () -> Unit,
    onAktivitaetEintragen: () -> Unit,
    onOpenTrainingProfile: () -> Unit,
    onDismissProfilHinweis: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        TodayHero(eintraege, heute)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (ortAuswahl.orte.isNotEmpty()) {
                OrtWechsler(ortAuswahl, onOrtWaehlen, onOpenOrte)
            }
            TextAktion(tr("Aktivität eintragen", "Log activity"), onClick = onAktivitaetEintragen)
        }
        if (zeigeProfilHinweis) {
            ProfilHinweisBlock(onOpen = onOpenTrainingProfile, onDismiss = onDismissProfilHinweis)
        }
    }
}

/** Die eine Hero-Fläche der Seite: was heute ansteht. Die Aktion sitzt unten in [UntereAktion]. */
@Composable
private fun TodayHero(eintraege: List<HeuteEintrag>, heute: LocalDate) {
    val bild = LocalStil.current.heroBild
    // Auf dem abgedunkelten Foto ist die Schrift in jedem Design weiß.
    val ext = MaterialTheme.extendedColors.let { if (bild == null) it else it.copy(onHero = Color.White, onHeroVariant = Color(0xFFEEEEEE)) }
    HeroFlaeche(bild, ext.heroBrush) {
        if (eintraege.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                Text(
                    tr("Heute · ${heute.toWeekday().anzeigename}", "Today · ${heute.toWeekday().anzeigename}"),
                    color = ext.onHeroVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(tr("Trainingsfrei", "Rest day"), color = ext.onHero, style = MaterialTheme.typography.displaySmall)
                Text(
                    tr("Für heute ist kein Plan eingetragen. Unter „Pläne“ kannst du jederzeit ein Training starten.", "No plan is set for today. You can start a workout any time under “Plans”."),
                    color = ext.onHeroVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            eintraege.forEach { (kopfzeile, plan) ->
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                    if (kopfzeile != null) {
                        Text(kopfzeile, color = ext.onHeroVariant, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(planText(plan.name), color = ext.onHero, style = MaterialTheme.typography.displaySmall)
                    plan.beschreibung?.takeIf { it.isNotBlank() }?.let {
                        Text(planText(it), color = ext.onHeroVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Die Hero-Fläche, in Designs mit Foto mit abgedunkeltem Bild dahinter. */
@Composable
private fun HeroFlaeche(bild: Int?, fuellung: Brush, inhalt: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().appFlaeche(RoundedCornerShape(Dimens.RadiusXl), fuellung)) {
        if (bild != null) {
            Image(painterResource(bild), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(FotoSchleier))
        }
        Column(
            modifier = Modifier.fillMaxWidth().then(if (bild != null) Modifier.heightIn(min = 168.dp) else Modifier).padding(Dimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM, if (bild != null) Alignment.Bottom else Alignment.Top),
            content = inhalt,
        )
    }
}

/**
 * „Deine Woche“: Wochenpunkte, Tagesziel, „Challenges x/3 · Platz n“ und am
 * Sonntag/Montag der Link „Wochenrückblick ansehen“ (öffnet Fortschritt → Statistik).
 */
@Composable
private fun DeineWocheBlock(
    days: List<DayStatus>,
    today: LocalDate,
    einheiten: Int,
    wochenziel: Int?,
    motivation: Motivation?,
    zeigeWochenrueckblick: Boolean,
    onOpenWochenrueckblick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = MaterialTheme.extendedColors
    val wochenInfo = buildList {
        if (wochenziel != null) {
            add(tr("$einheiten von $wochenziel ${if (wochenziel == 1) "Training" else "Trainings"}", "$einheiten of $wochenziel ${if (wochenziel == 1) "workout" else "workouts"}"))
        } else if (einheiten > 0) {
            add(tr("$einheiten ${if (einheiten == 1) "Training" else "Trainings"}", "$einheiten ${if (einheiten == 1) "workout" else "workouts"}"))
        }
    }.joinToString(" · ")

    AppGruppe(Dimens.SpaceM) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            AppSectionLabel(tr("Deine Woche", "Your week"))
            if (wochenInfo.isNotEmpty()) {
                Text(
                    wochenInfo,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (days.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEach { day ->
                    val istHeute = day.date == today
                    val status = when {
                        day.hasCompletedSession -> tr("trainiert", "trained")
                        istHeute && day.hasPlannedTraining -> tr("heute geplant", "planned today")
                        day.hasPlannedTraining -> tr("geplant", "planned")
                        else -> tr("frei", "free")
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "${day.weekday.anzeigename}: $status"
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(Dimens.DotSize)
                                .clip(punktForm)
                                .then(
                                    if (day.hasCompletedSession) {
                                        Modifier.background(ext.action)
                                    } else {
                                        Modifier.border(
                                            Dimens.DotRing,
                                            if (day.hasPlannedTraining) colors.primary else colors.outline,
                                            punktForm,
                                        )
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (day.hasCompletedSession) {
                                Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.onAction)
                            }
                        }
                        Text(
                            day.weekday.kurzform,
                            color = if (istHeute) colors.onSurface else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (istHeute) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        motivation?.let { m ->
            val ziel = m.tagesziel
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = tr("Tagesziel ${ziel.titel}: ${if (ziel.erreicht) "erreicht" else "offen"}", "Daily goal ${ziel.titel}: ${if (ziel.erreicht) "done" else "open"}")
                },
            ) {
                AuswahlPunkt(ziel.erreicht)
                Text(
                    tr("Heute: ${ziel.titel}", "Today: ${ziel.titel}") + (ziel.stand?.let { " ($it)" } ?: ""),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Text(
                tr("Challenges ${m.challengesErledigt}/${m.challenges.size} · Platz ${m.liga.platz}", "Challenges ${m.challengesErledigt}/${m.challenges.size} · rank ${m.liga.platz}"),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (zeigeWochenrueckblick) {
            TextAktion(tr("Wochenrückblick ansehen", "View weekly review"), onClick = onOpenWochenrueckblick)
        }
    }
}

/** Serie und heute Gegessenes nebeneinander; was es noch nicht gibt, fehlt statt einer Null. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZahlenBlock(serieWochen: Int, gegessenHeute: Int) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            if (serieWochen > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalAlignment = Alignment.Bottom) {
                    ZahlBlock(tr("Serie", "Streak"), "$serieWochen", if (serieWochen == 1) tr("Woche", "week") else tr("Wochen", "weeks"), MaterialTheme.typography.displaySmall)
                    SerienFlamme(serieWochen)
                }
            }
            if (gegessenHeute > 0) {
                ZahlBlock(tr("Heute gegessen", "Eaten today"), gegessenHeute.formatTausend(), "kcal", MaterialTheme.typography.displaySmall)
            }
        }
    }
}

/** Die Flamme neben der Serie lodert einmal auf, wenn die Serie seit dem letzten Ansehen gewachsen ist. */
@Composable
private fun SerienFlamme(serieWochen: Int) {
    val context = LocalContext.current
    val aktiv = rememberAnimationenAktiv()
    val groesse = remember { Animatable(1f) }
    LaunchedEffect(serieWochen) {
        val merker = context.getSharedPreferences("serie", Context.MODE_PRIVATE)
        val gewachsen = serieWochen > merker.getInt("gesehen", serieWochen)
        merker.edit().putInt("gesehen", serieWochen).apply()
        groesse.snapTo(1f)
        if (gewachsen && aktiv) {
            listOf(1.7f, 0.9f, 1.4f, 1f).forEach { groesse.animateTo(it, tween(Motion.MITTEL_MS)) }
        }
    }
    Icon(
        AppIcons.Streak,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp).graphicsLayer {
            scaleX = groesse.value
            scaleY = groesse.value
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
    )
}

@Composable
private fun LevelBlock(motivation: Motivation, onOpenLiga: () -> Unit) {
    val f = motivation.fortschritt
    AppGruppe(Dimens.SpaceXs) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Level ${f.level} · ${f.name}",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextAktion(tr("Liga", "League"), onClick = onOpenLiga)
        }
        AppBalken(f.anteil)
        Text(
            tr("${f.xpBisNaechstes.formatTausend()} XP bis Level ${f.level + 1}", "${f.xpBisNaechstes.formatTausend()} XP to level ${f.level + 1}"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * Untere Primäraktion: genau eine Pille direkt über der Navigation. Vorrang: „Fortsetzen“, sonst der erste Plan des
 * Tages, sonst „Pläne ansehen“. Weitere Pläne des Tages stehen als Textlinks darüber.
 */
@Composable
private fun UntereAktion(
    eintraege: List<HeuteEintrag>,
    fortsetzen: Boolean,
    onResume: () -> Unit,
    onStartSession: (TrainingPlan) -> Unit,
    onOpenPlaene: () -> Unit,
) {
    // Bei offenem Training kein zweites „starten“ daneben; andere Pläne startet man unter „Pläne“.
    val weitere = if (fortsetzen) emptyList() else eintraege.drop(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceXs),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
    ) {
        weitere.forEach { (_, plan) ->
            TextButton(
                onClick = { onStartSession(plan) },
                modifier = Modifier.heightIn(min = Dimens.TouchTarget),
            ) {
                Text(tr("${planText(plan.name)} starten", "Start ${planText(plan.name)}"), style = MaterialTheme.typography.titleMedium)
            }
        }
        when {
            fortsetzen -> HauptPille(tr("Training fortsetzen", "Resume workout"), onResume, icon = AppIcons.Play, onClickLabel = tr("Offenes Training fortsetzen", "Resume the open workout"))
            eintraege.isNotEmpty() -> {
                val plan = eintraege.first().plan
                HauptPille(
                    text = if (eintraege.size == 1) tr("Training starten", "Start workout") else tr("${planText(plan.name)} starten", "Start ${planText(plan.name)}"),
                    onClickLabel = tr("${planText(plan.name)} starten", "Start ${planText(plan.name)}"),
                    onClick = { onStartSession(plan) },
                    icon = AppIcons.Play,
                )
            }
            else -> HauptPille(tr("Pläne ansehen", "View plans"), onOpenPlaene)
        }
    }
}

/** Einmaliger Hinweis aufs Trainingsprofil, solange es leer ist. */
@Composable
private fun ProfilHinweisBlock(onOpen: () -> Unit, onDismiss: () -> Unit) {
    AppGruppe(Dimens.SpaceXs) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Pläne passend zu dir", "Plans that fit you"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            AppIconButton(onClick = onDismiss) {
                Icon(AppIcons.Close, contentDescription = tr("Hinweis ausblenden", "Hide hint"))
            }
        }
        Text(
            tr("Ein paar Angaben zu Ziel, Zeit und Ausrüstung — dann schlägt dir die App passende Trainingspläne vor.", "Tell the app your goal, time and equipment and it suggests matching plans."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextAktion(tr("Profil einrichten", "Set up profile"), onClick = onOpen)
    }
}

/**
 * Begonnenes, nie beendetes Training: „Fortsetzen“ sitzt als untere Aktion, hier stehen Zeitpunkt, Speichern (nach
 * Stunden ohne Satz) und Verwerfen.
 */
@Composable
private fun OpenSessionBlock(
    offen: OffeneSession,
    vergessen: Boolean,
    heute: LocalDate,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    var showDiscardDialog by remember { mutableStateOf(false) }
    val start = offen.session.startZeit
    val istHeute = start.atZone(ZoneId.systemDefault()).toLocalDate() == heute
    val zeit = when {
        !istHeute -> tr("vom ${start.toGermanDateTime()}", "from ${start.toGermanDateTime()}")
        vergessen -> tr("begonnen um ${start.toGermanTime()}", "started at ${start.toGermanTime()}")
        else -> tr("seit ${start.toGermanTime()}", "since ${start.toGermanTime()}")
    }

    AppGruppe(Dimens.SpaceXs) {
        AppSectionLabel(if (vergessen) tr("Nicht beendetes Training", "Unfinished workout") else tr("Training läuft noch", "Workout in progress"))
        Text(
            offen.session.planName?.let(::planText) ?: tr("Freies Training", "Quick workout"),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "$zeit · ${offen.anzahlSaetze.saetzeText()}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            if (vergessen && offen.anzahlSaetze > 0) {
                AppPrimaryButton(text = tr("Speichern", "Save"), icon = AppIcons.Check, onClick = onSave)
            }
            AppSecondaryButton(
                text = tr("Verwerfen", "Discard"),
                icon = AppIcons.Delete,
                onClick = { if (offen.anzahlSaetze > 0) showDiscardDialog = true else onDiscard() },
            )
        }
    }

    if (showDiscardDialog) {
        ConfirmDeleteDialog(
            title = tr("Training verwerfen?", "Discard workout?"),
            text = tr("${offen.anzahlSaetze.saetzeMitVerb("geht", "gehen")} verloren. Das lässt sich nicht rückgängig machen.", "${offen.anzahlSaetze.saetzeMitVerb("will be", "will be")} lost. This cannot be undone."),
            confirmLabel = tr("Verwerfen", "Discard"),
            onConfirm = {
                showDiscardDialog = false
                onDiscard()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}

/** Chip „Ort: Studio“ mit Auswahlmenü — der Ort steuert Übungsfilter, Ersatzvorschläge und Planvorschläge. */
@Composable
private fun OrtWechsler(auswahl: OrtAuswahl, onWaehlen: (Long?) -> Unit, onOpenOrte: () -> Unit) {
    var offen by remember { mutableStateOf(false) }
    Box {
        AppFilterChip(
            label = tr("Ort: ${auswahl.aktuell?.name ?: "wählen"}", "Place: ${auswahl.aktuell?.name ?: "choose"}"),
            selected = auswahl.aktuell != null,
            onClick = { offen = true },
        )
        DropdownMenu(expanded = offen, onDismissRequest = { offen = false }) {
            auswahl.orte.forEach { ort ->
                DropdownMenuItem(
                    text = { Text(if (ort.id == auswahl.aktuellerId) "${ort.name} ✓" else ort.name) },
                    onClick = { offen = false; onWaehlen(ort.id) },
                )
            }
            if (auswahl.aktuell != null) {
                DropdownMenuItem(text = { Text(tr("Kein Ort", "No place")) }, onClick = { offen = false; onWaehlen(null) })
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text(tr("Orte verwalten", "Manage places")) }, onClick = { offen = false; onOpenOrte() })
        }
    }
}
