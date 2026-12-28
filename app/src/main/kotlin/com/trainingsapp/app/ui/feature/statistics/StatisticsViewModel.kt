package com.trainingsapp.app.ui.feature.statistics

import java.time.ZoneId
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WochenanalyseQuelle
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.domain.insights.InsightEngine
import com.trainingsapp.app.domain.progression.LeichteWoche
import com.trainingsapp.app.domain.progression.LeichteWocheAngebot
import com.trainingsapp.app.domain.progression.saetzeSeit
import kotlinx.coroutines.flow.first
import java.time.Instant
import com.trainingsapp.app.domain.insights.SatzVorschlag
import com.trainingsapp.app.domain.insights.SatzVorschlagRechner
import kotlinx.coroutines.launch
import com.trainingsapp.app.domain.insights.MuskelErholung
import com.trainingsapp.app.domain.insights.Wochenanalyse
import com.trainingsapp.app.domain.insights.Wochenziel
import com.trainingsapp.app.domain.progression.UebungsFortschrittRechner
import com.trainingsapp.app.domain.records.PersonalRecordsCalculator
import com.trainingsapp.app.domain.statistics.MonatsrueckblickRechner
import com.trainingsapp.app.domain.statistics.StatisticsCalculator
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.domain.statistics.StrukturBilanzRechner
import com.trainingsapp.app.domain.statistics.TrainingsKalenderRechner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val exerciseRepository: ExerciseRepository,
    activityLogRepository: ActivityLogRepository,
    userProfileRepository: UserProfileRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
    wochenanalyseQuelle: WochenanalyseQuelle,
) : ViewModel() {

    private val zeitraum = MutableStateFlow(StatistikZeitraum.ZWOELF_WOCHEN)
    private val ausgewaehlteUebungId = MutableStateFlow<Long?>(null)
    private val heute = MutableStateFlow(LocalDate.now())

    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }

    /** Die zuletzt abgeschlossene Trainingswoche (bzw. am Sonntag die laufende), dauerhaft oben in der Statistik. */
    val wochenanalyse: StateFlow<Wochenanalyse?> = wochenanalyseQuelle.analyse(heute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val uebernommen = MutableStateFlow<SatzVorschlag?>(null)

    private class Planstand(val profile: UserProfile?, val plans: List<TrainingPlan>, val vorgaben: Map<Long, List<PlanExerciseSummary>>, val uebernommen: SatzVorschlag?, val leichteWoche: LeichteWoche?)

    private val profilUndPlaene = combine(
        userProfileRepository.observeProfile(),
        trainingPlanRepository.observeActivePlans(),
        trainingPlanRepository.observePlanExerciseSummaries(),
        uebernommen,
        trainingPreferencesRepository.leichteWoche,
    ) { profile, plans, vorgaben, erledigt, leicht -> Planstand(profile, plans, vorgaben, erledigt, leicht) }

    val uiState: StateFlow<StatistikUiState> = combine(
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        exerciseRepository.observeAll(),
        combine(zeitraum, heute, profilUndPlaene) { zr, tag, pp -> Triple(zr, tag, pp) },
        combine(ausgewaehlteUebungId, activityLogRepository.observeAll()) { id, aktivitaeten -> id to aktivitaeten },
    ) { sessions, sets, exercises, (zr, tag, profilPlaene), (uebungId, aktivitaeten) ->
        val profile = profilPlaene.profile
        val plans = profilPlaene.plans
        val jetzt = Instant.now()
        val leicht = profilPlaene.leichteWoche
        val laeuft = leicht != null && jetzt in leicht
        val angebot = !laeuft && LeichteWocheAngebot.passt(sessions, sets, leicht, jetzt)
        // Während und direkt nach der leichteren Woche gibt es so keinen Stagnations-Hinweis.
        val seither = saetzeSeit(leicht, sessions, sets)
        val insights = InsightEngine.berechne(sessions, sets, Wochenziel.aus(profile?.training, plans), stagnationAus = seither).take(2)
        val setsBySessionId = sets.groupBy { it.sessionId }
        val exercisesById = exercises.associateBy { it.id }
        val genutzeExerciseIds = sets.map { it.exerciseId }.toSet()
        val verfuegbareUebungen = exercises.filter { it.id in genutzeExerciseIds }
        val gewaehlteUebung = uebungId?.let { id -> exercisesById[id] } ?: verfuegbareUebungen.firstOrNull()

        StatistikUiState.Success(
            heute = tag,
            zeitraum = zr,
            haeufigkeit = StatisticsCalculator.trainingshaeufigkeit(sessions, zr, tag),
            volumen = StatisticsCalculator.gesamtvolumenProWoche(sessions, setsBySessionId, zr, tag),
            trainingszeit = StatisticsCalculator.trainingszeitMinutenProWoche(sessions, zr, tag),
            durchschnittsgewicht = StatisticsCalculator.durchschnittsgewichtProWoche(sets, zr, tag),
            muskelgruppenVerteilung = StatisticsCalculator.muskelgruppenVerteilung(sets, exercisesById, zr, tag),
            verfuegbareUebungen = verfuegbareUebungen,
            ausgewaehlteUebung = gewaehlteUebung,
            fortschritt = gewaehlteUebung?.let { UebungsFortschrittRechner.berechne(sets, it.id) },
            uebungsRekorde = PersonalRecordsCalculator.proUebung(sets),
            globaleRekorde = PersonalRecordsCalculator.global(sessions, setsBySessionId),
            trainingskalender = TrainingsKalenderRechner.berechne(sets, heute = tag, aktivitaeten = aktivitaeten),
            strukturBilanz = StrukturBilanzRechner.berechne(sets, exercisesById),
            insights = insights,
            leichteWocheBis = leicht?.takeIf { laeuft }?.bis?.minusSeconds(1)?.atZone(ZoneId.systemDefault())?.toLocalDate(),
            leichteWocheAngebot = angebot,
            satzVorschlag = insights.firstNotNullOfOrNull { insight ->
                insight.exerciseId?.let { SatzVorschlagRechner.berechne(it, sessions, seither, plans, profilPlaene.vorgaben) }
            },
            // Nur solange der Plan noch so dasteht: Nach eigener Bearbeitung wäre „Rückgängig“ irreführend.
            uebernommen = profilPlaene.uebernommen?.takeIf { u ->
                profilPlaene.vorgaben[u.planId].orEmpty().any { it.exerciseId == u.exerciseId && it.zielSaetze == u.nachher }
            },
            muskelErholung = if (sets.isEmpty()) emptyList() else MuskelErholung.berechne(sets, exercisesById),
            uebungen = exercises.filterNot { it.istArchiviert },
            monate = MonatsrueckblickRechner.berechne(sessions, sets, exercisesById),
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatistikUiState.Loading,
    )

    fun onZeitraumChange(neuerZeitraum: StatistikZeitraum) {
        zeitraum.value = neuerZeitraum
    }

    fun onSatzUebernehmen(vorschlag: SatzVorschlag) {
        viewModelScope.launch {
            val geaendert = trainingPlanRepository.aendereZielSaetze(vorschlag.planId, vorschlag.exerciseId, vorschlag.vorher, vorschlag.nachher)
            if (geaendert > 0) uebernommen.value = vorschlag
        }
    }

    fun onSatzZuruecknehmen() {
        val vorschlag = uebernommen.value ?: return
        uebernommen.value = null
        viewModelScope.launch {
            trainingPlanRepository.aendereZielSaetze(vorschlag.planId, vorschlag.exerciseId, vorschlag.nachher, vorschlag.vorher)
        }
    }

    fun onLeichteWocheStarten() {
        viewModelScope.launch { trainingPreferencesRepository.speichereLeichteWoche(LeichteWoche.ab(Instant.now())) }
    }

    fun onLeichteWocheVerschieben() {
        viewModelScope.launch {
            val letzte = trainingPreferencesRepository.leichteWoche.first()
            trainingPreferencesRepository.speichereLeichteWoche(LeichteWoche.verschoben(letzte, Instant.now()))
        }
    }

    fun onLeichteWocheBeenden() {
        viewModelScope.launch {
            val woche = trainingPreferencesRepository.leichteWoche.first() ?: return@launch
            val jetzt = Instant.now()
            // Schon abgelaufen (Bildschirm lange offen): nichts verlängern.
            if (jetzt >= woche.bis) return@launch
            val trainiert = workoutSessionRepository.getCompletedSessions().any { it.startZeit in woche } ||
                workoutSessionRepository.observeOpenSession().first()?.session?.startZeit?.let { it in woche } == true
            // Ohne Training darin war es ein Versehen: dann soll das Angebot nicht sechs Wochen lang fehlen.
            trainingPreferencesRepository.speichereLeichteWoche(if (trainiert) woche.copy(bis = jetzt) else null)
        }
    }

    fun onUebungAuswaehlen(exerciseId: Long) {
        ausgewaehlteUebungId.value = exerciseId
    }
}
