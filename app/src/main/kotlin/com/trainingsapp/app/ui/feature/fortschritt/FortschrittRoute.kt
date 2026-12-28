package com.trainingsapp.app.ui.feature.fortschritt

import com.trainingsapp.app.core.common.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.trainingsapp.app.core.designsystem.component.AnimierterAnsichtWechsel
import com.trainingsapp.app.core.designsystem.component.AnsichtUmschalter
import com.trainingsapp.app.ui.feature.history.list.HistoryListRoute
import com.trainingsapp.app.ui.feature.statistics.StatisticsRoute

enum class FortschrittAnsicht(val titel: String) {
    VERLAUF(tr("Verlauf", "History")),
    STATISTIK(tr("Statistik", "Statistics")),
    LIGA(tr("Liga", "League")),
    ;

    companion object {
        fun ausName(name: String?): FortschrittAnsicht =
            entries.firstOrNull { it.name == name } ?: VERLAUF
    }
}

/** Der Reiter „Fortschritt“: Verlauf (Standard), Statistik und Liga hinter einem Umschalter in der Kopfleiste. */
@Composable
fun FortschrittRoute(
    startAnsichtName: String? = null,
    onOpenSession: (Long) -> Unit,
    onStartTraining: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenUebung: (Long) -> Unit,
) {
    var ansicht by rememberSaveable { mutableStateOf(FortschrittAnsicht.ausName(startAnsichtName)) }
    var uebernommeneStartAnsicht by rememberSaveable { mutableStateOf(startAnsichtName) }
    if (startAnsichtName != null && startAnsichtName != uebernommeneStartAnsicht) {
        ansicht = FortschrittAnsicht.ausName(startAnsichtName)
        uebernommeneStartAnsicht = startAnsichtName
    }

    val umschalter: @Composable () -> Unit = {
        AnsichtUmschalter(
            optionen = FortschrittAnsicht.entries,
            gewaehlt = ansicht,
            beschriftung = { it.titel },
            onWaehlen = { ansicht = it },
        )
    }

    AnimierterAnsichtWechsel(ansicht) { ziel ->
        when (ziel) {
            FortschrittAnsicht.VERLAUF -> HistoryListRoute(
                onOpenSession = onOpenSession,
                onStartTraining = onStartTraining,
                umschalter = umschalter,
            )
            FortschrittAnsicht.STATISTIK -> StatisticsRoute(
                onStartTraining = onStartTraining,
                onOpenBodyMetrics = onOpenBodyMetrics,
                onOpenGoals = onOpenGoals,
                onOpenUebung = onOpenUebung,
                umschalter = umschalter,
            )
            FortschrittAnsicht.LIGA -> LigaRoute(umschalter = umschalter)
        }
    }
}
