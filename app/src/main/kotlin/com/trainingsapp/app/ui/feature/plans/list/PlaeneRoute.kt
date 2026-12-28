package com.trainingsapp.app.ui.feature.plans.list

import com.trainingsapp.app.core.common.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.trainingsapp.app.core.designsystem.component.AnimierterAnsichtWechsel
import com.trainingsapp.app.core.designsystem.component.AnsichtUmschalter
import com.trainingsapp.app.ui.feature.exercises.list.ExerciseListRoute

private enum class PlaeneAnsicht(val titel: String) { PLAENE(tr("Pläne", "Plans")), UEBUNGEN(tr("Übungen", "Exercises")) }

/**
 * Der Reiter „Pläne“: Trainingspläne und Übungen hinter einem Umschalter. Die Auswahl überlebt das Bearbeiten eines
 * Plans oder einer Übung, weil sie im Eintrag des Navigationsverlaufs gespeichert wird.
 */
@Composable
fun PlaeneRoute(
    onAddPlan: (altePlaeneArchivieren: Boolean) -> Unit,
    onEditPlan: (Long) -> Unit,
    onSessionStarted: (Long) -> Unit,
    onOpenSuggestions: () -> Unit,
    onAddExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
) {
    var ansicht by rememberSaveable { mutableStateOf(PlaeneAnsicht.PLAENE) }
    val umschalter: @Composable () -> Unit = {
        AnsichtUmschalter(
            optionen = PlaeneAnsicht.entries,
            gewaehlt = ansicht,
            beschriftung = { it.titel },
            onWaehlen = { ansicht = it },
        )
    }
    AnimierterAnsichtWechsel(ansicht) { ziel ->
        when (ziel) {
            PlaeneAnsicht.PLAENE -> PlanListRoute(
                onAddPlan = onAddPlan,
                onEditPlan = onEditPlan,
                onSessionStarted = onSessionStarted,
                onOpenSuggestions = onOpenSuggestions,
                umschalter = umschalter,
            )
            PlaeneAnsicht.UEBUNGEN -> ExerciseListRoute(
                onAddExercise = onAddExercise,
                onEditExercise = onEditExercise,
                umschalter = umschalter,
            )
        }
    }
}
