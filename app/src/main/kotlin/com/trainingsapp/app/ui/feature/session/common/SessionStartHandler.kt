package com.trainingsapp.app.ui.feature.session.common

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.domain.session.OpenSessionManager
import com.trainingsapp.app.domain.session.StartErgebnis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Trainingsstart inklusive Rückfrage bei offener Session. Wird von jedem ViewModel, das
 * Trainings starten kann (Dashboard, Planliste), per Injection eingebunden — die Dialoganzeige
 * übernimmt [OpenSessionConflictDialog].
 */
class SessionStartHandler @Inject constructor(
    private val openSessionManager: OpenSessionManager,
) {
    private val _konflikt = MutableStateFlow<StartErgebnis.OffeneSessionVorhanden?>(null)
    val konflikt: StateFlow<StartErgebnis.OffeneSessionVorhanden?> = _konflikt.asStateFlow()

    private var startLaeuft: Job? = null

    fun starte(scope: CoroutineScope, plan: TrainingPlan, onStarted: (Long) -> Unit) {
        // Ein zweiter Tipp vor dem Speichern sähe noch keine offene Session und legte eine weitere an.
        if (startLaeuft?.isActive == true) return
        startLaeuft = scope.launch {
            when (val ergebnis = openSessionManager.starte(plan)) {
                is StartErgebnis.Gestartet -> onStarted(ergebnis.sessionId)
                is StartErgebnis.OffeneSessionVorhanden -> _konflikt.value = ergebnis
            }
        }
    }

    fun fortsetzen(onStarted: (Long) -> Unit) {
        val konflikt = _konflikt.value ?: return
        _konflikt.value = null
        onStarted(konflikt.offen.session.id)
    }

    fun verwerfenUndNeuStarten(scope: CoroutineScope, onStarted: (Long) -> Unit) {
        val konflikt = _konflikt.value ?: return
        _konflikt.value = null
        scope.launch {
            openSessionManager.verwerfen(konflikt.offen.session.id)
            onStarted(openSessionManager.neuStarten(konflikt.plan))
        }
    }

    fun speichernUndNeuStarten(scope: CoroutineScope, onStarted: (Long) -> Unit) {
        val konflikt = _konflikt.value ?: return
        _konflikt.value = null
        scope.launch {
            openSessionManager.speichern(konflikt.offen)
            onStarted(openSessionManager.neuStarten(konflikt.plan))
        }
    }

    fun abbrechen() {
        _konflikt.value = null
    }
}
