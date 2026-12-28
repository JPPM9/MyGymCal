package com.trainingsapp.app.ui.feature.history.list

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.calories.Verbrauch
import com.trainingsapp.app.domain.history.SessionDeleter
import com.trainingsapp.app.domain.records.SessionRecords
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class HistoryListViewModel @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val sessionDeleter: SessionDeleter,
    activityLogRepository: ActivityLogRepository,
    userProfileRepository: UserProfileRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter())
    private val auswahl = MutableStateFlow<Set<Long>>(emptySet())
    private val heute = MutableStateFlow(LocalDate.now())

    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }

    val uiState: StateFlow<HistoryListUiState> = combine(
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        combine(filter, heute) { f, tag -> f to tag },
        combine(auswahl, activityLogRepository.observeAll(), userProfileRepository.observeProfile()) { a, akt, profil ->
            Triple(a, akt, profil?.gewichtKg)
        },
    ) { sessions, allSets, (currentFilter, heute), (selectedIds, aktivitaeten, gewicht) ->
        val setsBySession = allSets.groupBy { it.sessionId }
        val rekordeJeSession = SessionRecords.anzahlJeSession(allSets)
        val suche = currentFilter.suche.trim()
        fun liegtImZeitraum(datum: LocalDate) = when (currentFilter.zeitraum) {
            HistoryZeitraum.ALLE -> true
            HistoryZeitraum.WOCHE -> !datum.isBefore(heute.with(DayOfWeek.MONDAY))
            HistoryZeitraum.MONAT -> YearMonth.from(datum) == YearMonth.from(heute)
            HistoryZeitraum.JAHR -> datum.year == heute.year
        }

        val summaries = sessions.mapNotNull { session ->
            val sets = setsBySession[session.id].orEmpty()
            val datum = session.startZeit.atZone(ZoneId.systemDefault()).toLocalDate()
            val imZeitraum = liegtImZeitraum(datum)
            val passtZurUebung = currentFilter.exerciseId == null || sets.any { it.exerciseId == currentFilter.exerciseId }
            val exerciseNames = sets.sortedBy { it.timestamp }.map { standardText(it.exerciseName) }.distinct()
            val passtZurSuche = suche.isEmpty() ||
                (session.planName?.let(::planText) ?: tr("Freies Training", "Quick workout")).contains(suche, ignoreCase = true) ||
                exerciseNames.any { it.contains(suche, ignoreCase = true) }
            if (!imZeitraum || !passtZurUebung || !passtZurSuche) return@mapNotNull null
            HistorySessionSummary(
                session = session,
                volume = sets.totalVolume(),
                exerciseNames = exerciseNames,
                setCount = sets.size,
                rekorde = rekordeJeSession[session.id] ?: 0,
            )
        }
        // Eine Übungswahl blendet Aktivitäten aus (sie haben keine Übungen); die Suche greift auf Sportart und Notiz.
        val aktivitaetEintraege = if (currentFilter.exerciseId != null) {
            emptyList()
        } else {
            aktivitaeten
                .filter { liegtImZeitraum(it.datum) }
                .filter { suche.isEmpty() || it.sportart.anzeigename.contains(suche, ignoreCase = true) || it.notiz?.contains(suche, ignoreCase = true) == true }
                .map { HistoryAktivitaet(it, Verbrauch.kcalAktivitaet(it, gewicht)) }
        }
        val sessionsJeMonat = summaries.groupBy { YearMonth.from(it.datum) }
        val aktivitaetenJeMonat = aktivitaetEintraege.groupBy { YearMonth.from(it.datum) }
        val months = (sessionsJeMonat.keys + aktivitaetenJeMonat.keys)
            .map { monat -> HistoryMonth(monat, sessionsJeMonat[monat].orEmpty(), aktivitaetenJeMonat[monat].orEmpty()) }
            .sortedByDescending { it.monat }
        val exercises = allSets
            .distinctBy { it.exerciseId }
            .map { HistoryExerciseOption(it.exerciseId, standardText(it.exerciseName)) }
            .sortedBy { it.name.lowercase() }
        // Nur sichtbare Trainings bleiben ausgewählt — sonst würde ein Filterwechsel
        // unsichtbare Einträge mitlöschen.
        val sichtbar = summaries.map { it.session.id }.toSet()
        HistoryListUiState.Success(
            months = months,
            filter = currentFilter,
            availableExercises = exercises,
            hatTrainings = sessions.isNotEmpty() || aktivitaeten.isNotEmpty(),
            selectedIds = selectedIds intersect sichtbar,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryListUiState.Loading,
    )

    fun onZeitraumChange(zeitraum: HistoryZeitraum) = filter.update { it.copy(zeitraum = zeitraum) }
    fun onExerciseFilterChange(exerciseId: Long?) = filter.update { it.copy(exerciseId = exerciseId) }
    fun onSucheChange(suche: String) = filter.update { it.copy(suche = suche) }
    fun resetFilter() = filter.update { HistoryFilter() }

    fun toggleSelection(sessionId: Long) =
        auswahl.update { if (sessionId in it) it - sessionId else it + sessionId }

    fun clearSelection() = auswahl.update { emptySet() }

    fun deleteSelected() {
        val ids = (uiState.value as? HistoryListUiState.Success)?.selectedIds.orEmpty()
        if (ids.isEmpty()) return
        auswahl.update { emptySet() }
        viewModelScope.launch { sessionDeleter.loesche(ids) }
    }
}
