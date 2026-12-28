package com.trainingsapp.app.ui.feature.fortschritt

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AppGruppe
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.foundation.background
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
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.toGermanDate
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AuswahlPunkt
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.domain.achievements.AchievementKategorie
import com.trainingsapp.app.domain.motivation.Challenge
import com.trainingsapp.app.domain.motivation.LigaBewegung
import com.trainingsapp.app.domain.motivation.LigaStufe
import com.trainingsapp.app.domain.motivation.Motivation
import com.trainingsapp.app.domain.motivation.Rivalen
import com.trainingsapp.app.domain.motivation.Xp
import java.time.LocalDate
import java.time.temporal.IsoFields

@Composable
fun LigaRoute(
    umschalter: @Composable () -> Unit = {},
    viewModel: FortschrittViewModel = hiltViewModel(),
) {
    val motivation by viewModel.motivation.collectAsState()
    val erfolge by viewModel.erfolge.collectAsState()
    val heute by viewModel.heuteDatum.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    FortschrittScreen(
        motivation = motivation,
        erfolge = erfolge,
        heute = heute,
        umschalter = umschalter,
    )
}

/** Level, Herausforderungen, Liga, Duell, Serie und Erfolge — flach, die große Zahl ist das Level. */
@Composable
fun FortschrittScreen(
    motivation: Motivation?,
    erfolge: List<ErfolgAnzeige> = emptyList(),
    heute: LocalDate = LocalDate.now(),
    umschalter: @Composable () -> Unit = {},
) {
    val kw = heute.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(title = tr("Fortschritt", "Progress"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            },
        ) { padding ->
            if (motivation == null) return@Scaffold
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
            ) {
                item { LevelBlock(motivation) }
                item { ChallengesBlock(motivation, kw) }
                item { LigaBlock(motivation, kw) }
                item { DuellBlock(motivation) }
                item {
                    AppGruppe {
                        KvZeile(
                            name = tr("Trainingsserie", "Training streak"),
                            wert = tr("${motivation.serie.aktuell} ${if (motivation.serie.aktuell == 1) "Woche" else "Wochen"}", "${motivation.serie.aktuell} ${if (motivation.serie.aktuell == 1) "week" else "weeks"}"),
                            zweitzeile = tr("In Folge mit erreichtem Trainingsziel · Rekord: ${motivation.serie.laengste}", "In a row with the training goal reached · best: ${motivation.serie.laengste}"),
                        )
                    }
                }
                if (erfolge.isNotEmpty()) {
                    item { ErfolgeBlock(erfolge) }
                }
                item { Spielregeln() }
            }
        }
    }
}

@Composable
private fun LevelBlock(motivation: Motivation) {
    val f = motivation.fortschritt
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        ZahlBlock(
            label = "Level",
            zahl = "${f.level}",
            einheit = f.name,
            zahlStil = MaterialTheme.typography.numberHero,
            kontext = tr("${f.xp.formatTausend()} XP gesamt · diese Woche ${motivation.wochenXp.formatTausend()} XP", "${f.xp.formatTausend()} XP in total · ${motivation.wochenXp.formatTausend()} XP this week"),
        )
        AppBalken(f.anteil)
        Text(
            tr("${f.xpBisNaechstes.formatTausend()} XP bis Level ${f.level + 1} (${Xp.levelName(f.level + 1)})", "${f.xpBisNaechstes.formatTausend()} XP to level ${f.level + 1} (${Xp.levelName(f.level + 1)})"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ChallengesBlock(motivation: Motivation, kw: Int) {
    AppGruppe(Dimens.SpaceM) {
        AppSectionLabel(tr("Herausforderungen · KW $kw", "Challenges · week $kw"))
        motivation.challenges.forEach { ChallengeZeile(it) }
        Text(
            tr("Jede erledigte Herausforderung gibt ${Xp.JE_CHALLENGE} XP.", "Each completed challenge gives ${Xp.JE_CHALLENGE} XP."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ChallengeZeile(challenge: Challenge) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
            AuswahlPunkt(challenge.erledigt)
            Column(modifier = Modifier.weight(1f)) {
                Text(challenge.titel, color = colors.onSurface, style = MaterialTheme.typography.bodyMedium)
                Text(challenge.stand, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        AppBalken(challenge.anteil)
    }
}

@Composable
private fun LigaBlock(motivation: Motivation, kw: Int) {
    val liga = motivation.liga
    val standZeile = when (liga.vorwocheBewegung) {
        LigaBewegung.AUFSTIEG -> tr("Aufgestiegen in ${liga.stufe.anzeigename} · ${liga.standText}", "Promoted to ${liga.stufe.anzeigename} · ${liga.standText}")
        LigaBewegung.ABSTIEG -> tr("Abgestiegen in ${liga.stufe.anzeigename} · ${liga.standText}", "Relegated to ${liga.stufe.anzeigename} · ${liga.standText}")
        LigaBewegung.KEINE, LigaBewegung.KLASSENERHALT -> liga.standText
    }
    AppGruppe(Dimens.SpaceM) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            AppSectionLabel(tr("Liga · ${liga.stufe.anzeigename} · KW $kw", "League · ${liga.stufe.anzeigename} · week $kw"))
            Text(standZeile, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            AppSectionLabel(
                if (liga.spruch.istWochenfuehrender) {
                    tr("Wochenführender · ${liga.spruch.rivaleName} (simuliert)", "Leader of the week · ${liga.spruch.rivaleName} (simulated)")
                } else {
                    tr("Verfolger · ${liga.spruch.rivaleName} (simuliert)", "Chaser · ${liga.spruch.rivaleName} (simulated)")
                },
            )
            Text(
                tr("„${liga.spruch.text}“", "“${liga.spruch.text}”"),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        liga.plaetze.forEachIndexed { index, platz ->
            val rang = index + 1
            val zweitzeile = when {
                platz.simuliert && platz.profilKurz != null -> tr("simuliert · ${platz.profilKurz}", "simulated · ${platz.profilKurz}")
                platz.simuliert -> tr("simuliert", "simulated")
                rang <= Rivalen.AUFSTIEG_BIS_PLATZ && liga.stufe != LigaStufe.DIAMANT -> tr("Aufstiegsplatz", "Promotion place")
                rang >= Rivalen.ABSTIEG_AB_PLATZ && liga.stufe != LigaStufe.BRONZE -> tr("Abstiegsplatz", "Relegation place")
                else -> null
            }
            KvZeile(
                name = "$rang. ${platz.name}",
                wert = "${platz.xp.formatTausend()} XP",
                zweitzeile = zweitzeile,
                nameFarbe = if (platz.istDu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            tr("5 Stufen von Bronze bis Diamant: Platz 1 steigt am Wochenende auf, der letzte Platz steigt ab. ", "5 tiers from bronze to diamond: first place moves up at the weekend, last place moves down. ") +
                tr("Die Rivalen sind simuliert und wachsen mit deinem 4-Wochen-Schnitt.", "The rivals are simulated and grow with your 4-week average."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun DuellBlock(motivation: Motivation) {
    val duell = motivation.duell
    AppGruppe(Dimens.SpaceM) {
        AppSectionLabel(tr("Duell: du gegen dich vor 4 Wochen", "Duel: you against yourself 4 weeks ago"))
        Text(duell.text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        if (duell.hatVergleich) {
            KvZeile(tr("Diese Woche bis heute", "This week so far"), "${duell.jetztXp.formatTausend()} XP", zweitzeile = tr("ohne Herausforderungs-Prämien", "without challenge bonuses"))
            KvZeile(tr("Vor 4 Wochen, gleicher Zeitraum", "4 weeks ago, same period"), "${duell.damalsXp.formatTausend()} XP")
        }
        if (motivation.uebungsDuelle.isNotEmpty()) {
            Text(tr("Letzte Einheit", "Last workout"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            motivation.uebungsDuelle.forEach { KvZeile(name = it.uebung, wert = "${it.jetztKg} kg", zweitzeile = it.text) }
        }
    }
}

@Composable
private fun ErfolgeBlock(erfolge: List<ErfolgAnzeige>) {
    val freigeschaltet = erfolge.count { it.freigeschaltetAm != null }
    AppGruppe(Dimens.SpaceL) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            AppSectionLabel(tr("Erfolge", "Achievements"))
            Text(
                tr("$freigeschaltet von ${erfolge.size} freigeschaltet", "$freigeschaltet of ${erfolge.size} unlocked"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        AchievementKategorie.entries.forEach { kategorie ->
            val gruppe = erfolge.filter { it.definition.kategorie == kategorie }
            if (gruppe.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
                    AppSectionLabel(kategorie.anzeigename)
                    gruppe.forEach { ErfolgZeile(it) }
                }
            }
        }
    }
}

@Composable
private fun ErfolgZeile(item: ErfolgAnzeige) {
    val colors = MaterialTheme.colorScheme
    val offen = item.freigeschaltetAm == null
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        if (offen) MaterialTheme.extendedColors.feld else colors.primaryContainer,
                        punktForm,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (offen) AppIcons.Locked else AppIcons.Achievements,
                    contentDescription = null,
                    tint = if (offen) colors.onSurfaceVariant else colors.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                    Text(
                        item.definition.titel,
                        color = if (offen) colors.onSurfaceVariant else colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (offen) {
                        Text(
                            item.fortschritt.standText,
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    item.definition.beschreibung,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (item.freigeschaltetAm != null) {
                    Text(
                        tr("Freigeschaltet am ${item.freigeschaltetAm.toGermanDate()}", "Unlocked on ${item.freigeschaltetAm.toGermanDate()}"),
                        color = colors.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (offen) {
            AppBalken(item.fortschritt.anteil)
        }
    }
}

@Composable
private fun Spielregeln() {
    Text(
        tr("So zählen die Punkte: Einheit ${Xp.JE_EINHEIT}, Arbeitssatz ${Xp.JE_ARBEITSSATZ}, Rekord ${Xp.JE_REKORD}, ", "How points count: workout ${Xp.JE_EINHEIT}, working set ${Xp.JE_ARBEITSSATZ}, record ${Xp.JE_REKORD}, ") +
            tr("Aktivität 1 je ${Xp.AKTIVITAET_MINUTEN_JE_PUNKT} Min. (höchstens ${Xp.AKTIVITAET_MAX_JE_TAG} am Tag), ", "activity 1 per ${Xp.AKTIVITAET_MINUTEN_JE_PUNKT} min (at most ${Xp.AKTIVITAET_MAX_JE_TAG} a day), ") +
            tr("Herausforderung ${Xp.JE_CHALLENGE}, Tagesziel ${Xp.JE_TAGESZIEL}. Ernährung zählt nicht.", "challenge ${Xp.JE_CHALLENGE}, daily goal ${Xp.JE_TAGESZIEL}. Food does not count."),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}
