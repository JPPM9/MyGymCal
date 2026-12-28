package com.trainingsapp.app.ui.feature.history.detail

import kotlinx.coroutines.flow.asStateFlow
import com.trainingsapp.app.domain.session.SatzNummern
import com.trainingsapp.app.domain.session.SatzAktion
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.domain.session.AufwaermErkennung
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.domain.achievements.AchievementSync
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSessionDetail
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.domain.history.SatzTrendRechner
import com.trainingsapp.app.domain.history.SessionDeleter
import com.trainingsapp.app.domain.records.SessionRecords
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val sessionDeleter: SessionDeleter,
    private val achievementSync: AchievementSync,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle.get<Long>("sessionId"))

    // Nach dem Löschen bis zum Zurücknavigieren "Loading" statt kurz "nicht gefunden" zeigen.
    private val wirdGeloescht = MutableStateFlow(false)

    // Vergleichssätze (letztes Training je Übung) hängen an den Übungen dieser Einheit — pro Detail-Stand neu.
    private val detailMitVorher = workoutSessionRepository.observeSessionDetail(sessionId)
        .mapLatest { detail -> detail?.let { it to vorherigeSaetze(it) } }

    val uiState: StateFlow<SessionDetailUiState> = combine(
        detailMitVorher,
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        trainingPreferencesRepository.bestaetigteArbeitssaetze,
        wirdGeloescht,
    ) { detailUndVorher, alleSaetze, bestaetigt, loeschen ->
        when {
            loeschen -> SessionDetailUiState.Loading
            detailUndVorher == null -> SessionDetailUiState.NotFound
            else -> {
                val (detail, vorher) = detailUndVorher
                val nachUebung = detail.sets.groupBy { it.exerciseId }
                SessionDetailUiState.Success(
                    detail = detail,
                    trends = nachUebung.flatMap { (exerciseId, saetze) ->
                        SatzTrendRechner.trends(saetze, vorher[exerciseId].orEmpty()).entries
                    }.associate { it.key to it.value },
                    rekorde = SessionRecords.fuer(sessionId, alleSaetze),
                    aufwaermVerdacht = nachUebung.mapValues { (exerciseId, saetze) ->
                        AufwaermErkennung.verdaechtige(saetze, vorher[exerciseId].orEmpty(), bestaetigt)
                    }.filterValues { it.isNotEmpty() },
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SessionDetailUiState.Loading,
    )

    private suspend fun vorherigeSaetze(detail: WorkoutSessionDetail): Map<Long, List<SetEntry>> =
        detail.sets.map { it.exerciseId }.distinct().associateWith { exerciseId ->
            workoutSessionRepository.getPreviousSessionSets(
                exerciseId = exerciseId,
                before = detail.session.startZeit,
                excludeSessionId = sessionId,
            )
        }

    fun updateSet(set: SetEntry) {
        viewModelScope.launch {
            workoutSessionRepository.updateSet(set)
            synchronisiereErfolge()
        }
    }

    fun markiereAlsAufwaermsaetze(saetze: List<SetEntry>) {
        viewModelScope.launch {
            saetze.forEach { workoutSessionRepository.updateSet(it.copy(satzTyp = SatzTyp.AUFWAERMSATZ)) }
            synchronisiereErfolge()
        }
    }

    fun bestaetigeArbeitssaetze(saetze: List<SetEntry>) {
        viewModelScope.launch {
            trainingPreferencesRepository.bestaetigeArbeitssaetze(saetze.map(AufwaermErkennung::schluessel).toSet())
        }
    }

    /** Geänderte Sätze ändern Volumen und Rekorde — Erfolge in beide Richtungen nachziehen. */
    private suspend fun synchronisiereErfolge() {
        achievementSync.entferneNichtMehrErfuellte()
        achievementSync.schalteNeueFrei()
    }

    // ---- Wischgesten auf Sätzen (Löschen mit Rückgängig, Duplizieren) ----

    private val _satzAktion = MutableStateFlow<SatzAktion?>(null)
    val satzAktion: StateFlow<SatzAktion?> = _satzAktion.asStateFlow()
    private var satzAktionZaehler = 0L

    private fun saetzeDerEinheit(): List<SetEntry> =
        (uiState.value as? SessionDetailUiState.Success)?.detail?.sets.orEmpty()

    fun loescheSatz(set: SetEntry) {
        // Der letzte Satz bleibt: eine Einheit ohne Sätze würde Historie und Serie verfälschen —
        // dafür gibt es „Training löschen“.
        if (saetzeDerEinheit().size <= 1) return
        viewModelScope.launch {
            workoutSessionRepository.deleteSet(set)
            meldeSatzAktion(SatzAktion.Art.GELOESCHT, set)
            synchronisiereErfolge()
        }
    }

    fun dupliziereSatz(set: SetEntry) {
        val dieserUebung = saetzeDerEinheit().filter { it.exerciseId == set.exerciseId }
        // Zeitstempel hinter dem letzten Satz der Übung, nicht „jetzt“: Das Training liegt in der
        // Vergangenheit, und Rekord-/Statistikdaten hängen am Satzzeitpunkt.
        val zeitpunkt = (dieserUebung.maxOfOrNull { it.timestamp } ?: set.timestamp).plusSeconds(1)
        viewModelScope.launch {
            val kopie = set.copy(id = 0, satzNummer = SatzNummern.naechste(dieserUebung), timestamp = zeitpunkt)
            val neueId = workoutSessionRepository.logSet(kopie)
            meldeSatzAktion(SatzAktion.Art.DUPLIZIERT, kopie.copy(id = neueId))
            synchronisiereErfolge()
        }
    }

    fun macheSatzAktionRueckgaengig() {
        val aktion = _satzAktion.value ?: return
        _satzAktion.value = null
        viewModelScope.launch {
            when (aktion.art) {
                SatzAktion.Art.GELOESCHT -> workoutSessionRepository.logSet(aktion.satz)
                SatzAktion.Art.DUPLIZIERT -> workoutSessionRepository.deleteSet(aktion.satz)
            }
            synchronisiereErfolge()
        }
    }

    private fun meldeSatzAktion(art: SatzAktion.Art, satz: SetEntry) {
        _satzAktion.value = SatzAktion(++satzAktionZaehler, art, satz)
    }

    fun clearSatzAktion() {
        _satzAktion.value = null
    }

    fun deleteSession(onDeleted: () -> Unit) {
        wirdGeloescht.value = true
        viewModelScope.launch {
            sessionDeleter.loesche(listOf(sessionId))
            onDeleted()
        }
    }
}
