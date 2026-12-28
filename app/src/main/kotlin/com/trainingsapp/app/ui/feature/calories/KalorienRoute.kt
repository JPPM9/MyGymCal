package com.trainingsapp.app.ui.feature.calories

import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trainingsapp.app.ui.feature.tagebuch.EintragBearbeitenDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetEditor
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetNullbarSaver
import com.trainingsapp.app.ui.feature.aktivitaet.neueAktivitaet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.designsystem.component.AnimierterAnsichtWechsel
import com.trainingsapp.app.core.designsystem.component.AnsichtUmschalter
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.ui.feature.tagebuch.KalorienStatistikScreen
import com.trainingsapp.app.ui.feature.tagebuch.KalorienStatistikViewModel
import com.trainingsapp.app.ui.feature.tagebuch.LebensmittelSheet
import com.trainingsapp.app.ui.feature.tagebuch.TagebuchScreen
import com.trainingsapp.app.ui.feature.tagebuch.TagebuchViewModel

private enum class KalorienAnsicht(val titel: String) { TAGEBUCH(tr("Tagebuch", "Diary")), STATISTIK(tr("Statistik", "Statistics")), RECHNER(tr("Rechner", "Calculator")) }

/** Der Kalorien-Tab: Tagebuch (Standard), Statistik und Kalorienrechner hinter einem Umschalter. */
@Composable
fun KalorienRoute(
    onOpenBodyMetrics: () -> Unit,
    onOpenGoals: () -> Unit,
) {
    var ansicht by rememberSaveable { mutableStateOf(KalorienAnsicht.TAGEBUCH) }
    val umschalter: @Composable () -> Unit = {
        AnsichtUmschalter(
            optionen = KalorienAnsicht.entries,
            gewaehlt = ansicht,
            beschriftung = { it.titel },
            onWaehlen = { ansicht = it },
        )
    }
    AnimierterAnsichtWechsel(ansicht) { ziel ->
        when (ziel) {
            KalorienAnsicht.RECHNER -> CaloriesRoute(
                onOpenBodyMetrics = onOpenBodyMetrics,
                onOpenGoals = onOpenGoals,
                umschalter = umschalter,
            )
            KalorienAnsicht.TAGEBUCH -> TagebuchRoute(umschalter, onZumRechner = { ansicht = KalorienAnsicht.RECHNER })
            KalorienAnsicht.STATISTIK -> StatistikRoute(umschalter, onZumTagebuch = { ansicht = KalorienAnsicht.TAGEBUCH })
        }
    }
}

@Composable
private fun TagebuchRoute(umschalter: @Composable () -> Unit, onZumRechner: () -> Unit, viewModel: TagebuchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    var hinzufuegenZu by rememberSaveable { mutableStateOf<Mahlzeit?>(null) }
    var aktivitaet by rememberSaveable(stateSaver = AktivitaetNullbarSaver) { mutableStateOf(null) }
    TagebuchScreen(
        uiState = uiState,
        umschalter = umschalter,
        onTagVerschieben = viewModel::verschiebeTag,
        onHeute = viewModel::zuHeute,
        onTrinken = viewModel::trinke,
        onLoeschen = viewModel::loeschen,
        onDuplizieren = viewModel::duplizieren,
        onRueckgaengig = viewModel::rueckgaengig,
        onAktionAngezeigt = viewModel::aktionAngezeigt,
        onHinzufuegen = { hinzufuegenZu = it },
        onBearbeiten = viewModel::bearbeite,
        onZumRechner = onZumRechner,
        onAktivitaetEintragen = { aktivitaet = neueAktivitaet(uiState.datum) },
        onAktivitaetBearbeiten = { aktivitaet = it },
        onWieAmVortag = viewModel::wieAmVortag,
        onAlsGericht = viewModel::alsGericht,
    )
    aktivitaet?.let { AktivitaetEditor(it, onFertig = { aktivitaet = null }) }
    uiState.bearbeitung?.let { bearbeitung ->
        // key: ein anderer Eintrag startet den Dialog mit frischen Eingaben.
        androidx.compose.runtime.key(bearbeitung.eintrag.id) {
            EintragBearbeitenDialog(
                bearbeitung = bearbeitung,
                onSpeichern = viewModel::speichereKorrektur,
                onLoeschen = viewModel::loescheInBearbeitung,
                onLebensmittelKorrigieren = viewModel::korrigiereLebensmittel,
                onAbbrechen = viewModel::bearbeitungBeenden,
            )
        }
    }
    hinzufuegenZu?.let { mahlzeit ->
        LebensmittelSheet(mahlzeit = mahlzeit, datum = uiState.datum, onDismiss = { hinzufuegenZu = null })
    }
}

@Composable
private fun StatistikRoute(umschalter: @Composable () -> Unit, onZumTagebuch: () -> Unit, viewModel: KalorienStatistikViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    KalorienStatistikScreen(uiState = uiState, umschalter = umschalter, onZeitraumChange = viewModel::onZeitraumChange, onZumTagebuch = onZumTagebuch)
}
