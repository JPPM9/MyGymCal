package com.trainingsapp.app.ui.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetEditor
import com.trainingsapp.app.ui.feature.aktivitaet.AktivitaetNullbarSaver
import com.trainingsapp.app.ui.feature.aktivitaet.neueAktivitaet
import com.trainingsapp.app.ui.feature.session.common.OpenSessionConflictDialog

@Composable
fun DashboardRoute(
    onSessionStarted: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfil: () -> Unit,
    onOpenLiga: () -> Unit,
    onOpenWochenrueckblick: () -> Unit,
    onOpenTrainingProfile: () -> Unit,
    onOpenOrte: () -> Unit,
    onOpenPlaene: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val startKonflikt by viewModel.startKonflikt.collectAsState()
    val zeigeProfilHinweis by viewModel.zeigeProfilHinweis.collectAsState()
    val profilName by viewModel.profilName.collectAsState()
    val motivation by viewModel.motivation.collectAsState()
    val gegessenHeute by viewModel.gegessenHeute.collectAsState()
    val ortAuswahl by viewModel.ortAuswahl.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.aktualisiereDatum()
        onPauseOrDispose {}
    }
    var aktivitaet by rememberSaveable(stateSaver = AktivitaetNullbarSaver) { mutableStateOf(null) }
    DashboardScreen(
        uiState = uiState,
        profilName = profilName,
        motivation = motivation,
        gegessenHeute = gegessenHeute,
        zeigeProfilHinweis = zeigeProfilHinweis,
        ortAuswahl = ortAuswahl,
        onStartSession = { plan -> viewModel.startSession(plan, onSessionStarted) },
        onResumeOpenSession = { viewModel.resumeOpenSession(onSessionStarted) },
        onSaveOpenSession = viewModel::saveOpenSession,
        onDiscardOpenSession = viewModel::discardOpenSession,
        onOpenSettings = onOpenSettings,
        onOpenProfil = onOpenProfil,
        onOpenLiga = onOpenLiga,
        onOpenWochenrueckblick = onOpenWochenrueckblick,
        onOpenPlaene = onOpenPlaene,
        onOrtWaehlen = viewModel::waehleOrt,
        onOpenOrte = onOpenOrte,
        onOpenTrainingProfile = onOpenTrainingProfile,
        onDismissProfilHinweis = viewModel::blendeProfilHinweisAus,
        onAktivitaetEintragen = { aktivitaet = neueAktivitaet(uiState.heute) },
    )
    aktivitaet?.let { AktivitaetEditor(it, onFertig = { aktivitaet = null }) }
    startKonflikt?.let { konflikt ->
        OpenSessionConflictDialog(
            konflikt = konflikt,
            onFortsetzen = { viewModel.continueOpenSession(onSessionStarted) },
            onSpeichernUndNeuStarten = { viewModel.saveOpenSessionAndStart(onSessionStarted) },
            onVerwerfenUndNeuStarten = { viewModel.discardOpenSessionAndStart(onSessionStarted) },
            onAbbrechen = viewModel::cancelStart,
        )
    }
}
