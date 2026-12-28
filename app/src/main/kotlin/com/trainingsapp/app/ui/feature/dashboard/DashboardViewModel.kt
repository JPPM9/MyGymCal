package com.trainingsapp.app.ui.feature.dashboard

import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.trainingsapp.app.data.repository.TagebuchRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.domain.insights.Wochenziel
import com.trainingsapp.app.data.model.wochenserie
import com.trainingsapp.app.data.preferences.ThemePreferencesRepository
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.data.repository.MotivationQuelle
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.motivation.Motivation
import com.trainingsapp.app.domain.nutrition.WochenrueckblickRechner
import com.trainingsapp.app.domain.plans.RotationsPlaner
import com.trainingsapp.app.domain.session.OpenSessionManager
import com.trainingsapp.app.ui.feature.session.common.SessionStartHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Reine Berechnung für die Startseite — ohne Android-/Flow-Abhängigkeit direkt testbar. */
internal fun berechneDashboardUiState(
    today: LocalDate,
    plans: List<TrainingPlan>,
    sessions: List<WorkoutSession>,
    openSession: OffeneSession?,
    aktivitaeten: List<Aktivitaet>,
    zoneId: ZoneId = ZoneId.systemDefault(),
    profil: TrainingProfile? = null,
): DashboardUiState {
    val todayWeekday = today.toWeekday()
    val todaysPlans = plans.filter { todayWeekday in it.wochentage }

    // Ein Tag zählt als aktiv, wenn trainiert oder eine Aktivität (Joggen, Fußball …) eingetragen wurde.
    val aktivitaetstage = aktivitaeten.map { it.datum }.toSet()
    val sessionDates = sessions.map { it.startZeit.atZone(zoneId).toLocalDate() }.toSet() + aktivitaetstage
    val wochenziel = Wochenziel.aus(profil, plans)?.einheiten

    val weekStart = today.with(DayOfWeek.MONDAY)
    val weekOverview = (0..6).map { offset ->
        val date = weekStart.plusDays(offset.toLong())
        val weekday = date.toWeekday()
        DayStatus(
            date = date,
            weekday = weekday,
            hasPlannedTraining = plans.any { weekday in it.wochentage },
            hasCompletedSession = date in sessionDates,
        )
    }

    return DashboardUiState(
        heute = today,
        todaysPlans = todaysPlans,
        rotationNext = RotationsPlaner.naechster(plans, sessions),
        openSession = openSession,
        openSessionForgotten = openSession?.let { OpenSessionManager.istVergessen(it) } ?: false,
        serieWochen = wochenserie(sessions.map { it.startZeit.atZone(zoneId).toLocalDate() }, wochenziel, today).aktuell,
        weekOverview = weekOverview,
        einheitenDieseWoche = sessions.count { it.startZeit.atZone(zoneId).toLocalDate() in weekStart..today },
        wochenziel = wochenziel,
        zeigeWochenrueckblick = WochenrueckblickRechner.zeigeAufStartseite(today),
        isLoading = false,
    )
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    trainingPlanRepository: TrainingPlanRepository,
    workoutSessionRepository: WorkoutSessionRepository,
    userProfileRepository: UserProfileRepository,
    private val openSessionManager: OpenSessionManager,
    private val sessionStartHandler: SessionStartHandler,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
    locationRepository: LocationRepository,
    activityLogRepository: ActivityLogRepository,
    motivationQuelle: MotivationQuelle,
    tagebuchRepository: TagebuchRepository,
    themePreferencesRepository: ThemePreferencesRepository,
) : ViewModel() {

    val profilName: StateFlow<String> = themePreferencesRepository.profilName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val ortAuswahl: StateFlow<OrtAuswahl> = combine(
        locationRepository.observeAll(),
        trainingPreferencesRepository.aktuellerOrtId,
    ) { orte, aktuell -> OrtAuswahl(orte, aktuell?.takeIf { id -> orte.any { it.id == id } }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrtAuswahl())

    fun waehleOrt(id: Long?) {
        viewModelScope.launch { trainingPreferencesRepository.setAktuellerOrt(id) }
    }

    private val heute = MutableStateFlow(LocalDate.now())

    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }

    /** Level, Tagesziel und Woche (Herausforderungen, Liga) — aus der Historie berechnet. */
    val motivation: StateFlow<Motivation?> = motivationQuelle.motivation(heute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val gegessenHeute: StateFlow<Int> = heute
        .flatMapLatest { tagebuchRepository.observeEintraege(it) }
        .map { eintraege -> eintraege.sumOf { it.naehrwerte.kcal }.roundToInt() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Einmaliger Hinweis aufs Trainingsprofil — nur solange es leer ist und nicht weggeklickt wurde. */
    val zeigeProfilHinweis: StateFlow<Boolean> = combine(
        userProfileRepository.observeProfile(),
        trainingPreferencesRepository.profilHinweisAusgeblendet,
    ) { profile, ausgeblendet -> !ausgeblendet && (profile?.training?.istLeer ?: true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun blendeProfilHinweisAus() {
        viewModelScope.launch { trainingPreferencesRepository.blendeProfilHinweisAus() }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        heute,
        combine(trainingPlanRepository.observeActivePlans(), userProfileRepository.observeProfile(), ::Pair),
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeOpenSession(),
        activityLogRepository.observeAll(),
    ) { today, (plans, profil), sessions, openSession, aktivitaeten ->
        berechneDashboardUiState(today, plans, sessions, openSession, aktivitaeten, profil = profil?.training)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    // Trainingsstart mit Rückfrage bei offener Session (siehe SessionStartHandler).
    val startKonflikt = sessionStartHandler.konflikt

    fun startSession(plan: TrainingPlan, onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.starte(viewModelScope, plan, onSessionCreated)

    fun continueOpenSession(onSessionCreated: (Long) -> Unit) = sessionStartHandler.fortsetzen(onSessionCreated)

    fun saveOpenSessionAndStart(onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.speichernUndNeuStarten(viewModelScope, onSessionCreated)

    fun discardOpenSessionAndStart(onSessionCreated: (Long) -> Unit) =
        sessionStartHandler.verwerfenUndNeuStarten(viewModelScope, onSessionCreated)

    fun cancelStart() = sessionStartHandler.abbrechen()

    fun resumeOpenSession(onSessionCreated: (Long) -> Unit) {
        uiState.value.openSession?.let { onSessionCreated(it.session.id) }
    }

    fun saveOpenSession() {
        val offen = uiState.value.openSession ?: return
        viewModelScope.launch { openSessionManager.speichern(offen) }
    }

    fun discardOpenSession() {
        val offen = uiState.value.openSession ?: return
        viewModelScope.launch { openSessionManager.verwerfen(offen.session.id) }
    }
}
