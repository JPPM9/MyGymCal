package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.data.repository.MotivationQuelle
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.domain.session.DoppeltippSperre
import com.trainingsapp.app.domain.session.SatzNummern
import com.trainingsapp.app.domain.session.UebungsAenderung
import com.trainingsapp.app.domain.session.UebungsListe
import com.trainingsapp.app.domain.session.UebungsSlot
import com.trainingsapp.app.domain.session.UebungsStatus
import com.trainingsapp.app.core.common.saetzeMitVerb
import com.trainingsapp.app.domain.session.SatzAktion
import com.trainingsapp.app.domain.motivation.Rivalen
import com.trainingsapp.app.domain.motivation.Xp
import com.trainingsapp.app.domain.records.SessionRecords
import com.trainingsapp.app.domain.session.AufwaermErkennung
import com.trainingsapp.app.domain.records.Rekordregel
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.core.notification.PausenAlarmPlaner
import com.trainingsapp.app.core.notification.SessionNotifier
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.preferences.GespeichertePause
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.achievements.AchievementSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class ActiveSessionViewModel @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    private val achievementSync: AchievementSync,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
    private val sessionNotifier: SessionNotifier,
    private val pausenAlarmPlaner: PausenAlarmPlaner,
    private val exerciseRepository: ExerciseRepository,
    private val motivationQuelle: MotivationQuelle,
    locationRepository: LocationRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle.get<Long>("sessionId"))

    private val _uiState = MutableStateFlow(ActiveSessionUiState(sessionId = sessionId))
    val uiState: StateFlow<ActiveSessionUiState> = _uiState.asStateFlow()

    // Gegen eine feste Endzeit gerechnet statt einen Zähler herunterzuzählen: driftet nicht
    // bei verzögerten Ticks, und "+30 s" verschiebt nur den Endzeitpunkt.
    private var restTimerJob: Job? = null
    private var restTimerEnde: Instant? = null
    private var benachrichtigungAktiv = true

    // Die Übungsliste dieser Einheit (Tausch, Entfernen, Hinzufügen gelten nur hier, der Plan bleibt unberührt).
    // Null = noch unverändert, dann gilt die Plan-Reihenfolge. In den Einstellungen gespeichert, damit die Änderungen
    // auch nach „Zurück“ und „Training fortsetzen“ noch da sind.
    private var slots: List<UebungsSlot>? = null

    // Plan-Übungen (Ziel, Pause, Supersatz) und alle bekannten Übungen, um aus den Zeilen Blöcke zu bauen.
    private var planBasis: List<PlanExercise> = emptyList()
    private val bekannteUebungen = mutableMapOf<Long, Exercise>()
    private var vorAktion: List<UebungsSlot>? = null
    private var aktionsZaehler = 0L

    // IDs, für die Vergleichsdaten („letztes Mal“, Bestwert) schon geladen sind — beim Tausch kommen neue dazu.
    private val geladeneVergleiche = mutableSetOf<Long>()

    init {
        viewModelScope.launch {
            trainingPreferencesRepository.stangenGewichtKg.collect { kg ->
                _uiState.update { it.copy(stangenGewichtKg = kg) }
            }
        }
        viewModelScope.launch {
            trainingPreferencesRepository.benachrichtigungGefragt.collect { gefragt ->
                _uiState.update { it.copy(benachrichtigungGefragt = gefragt) }
            }
        }
        viewModelScope.launch {
            exerciseRepository.observeActive().collect { uebungen ->
                _uiState.update { it.copy(alleUebungen = uebungen) }
                baueNeu()
            }
        }
        viewModelScope.launch {
            combine(locationRepository.observeAll(), trainingPreferencesRepository.aktuellerOrtId) { orte, id ->
                orte.firstOrNull { it.id == id }
            }.collect { ort -> _uiState.update { it.copy(ort = ort) } }
        }
        viewModelScope.launch {
            trainingPreferencesRepository.bestaetigteArbeitssaetze.collect { schluessel ->
                _uiState.update { it.copy(bestaetigteArbeitssaetze = schluessel) }
            }
        }
        viewModelScope.launch {
            combine(_uiState, trainingPreferencesRepository.sessionBenachrichtigungAktiv) { state, aktiv ->
                benachrichtigungAktiv = aktiv
                benachrichtigungsZiel(state, aktiv)
            }.distinctUntilChanged().collect(::zeigeBenachrichtigung)
        }
        viewModelScope.launch {
            workoutSessionRepository.observeSessionDetail(sessionId).collect { detail ->
                if (detail == null) return@collect
                planBasis = detail.session.planId?.let { planId ->
                    trainingPlanRepository.observePlanDetail(planId).first()?.exercises
                }.orEmpty()
                planBasis.forEach { bekannteUebungen[it.exercise.id] = it.exercise }
                if (slots == null) slots = trainingPreferencesRepository.uebungsListe(sessionId)?.let { UebungsListe.dekodieren(it) }
                val geloggt = detail.sets.map { it.exerciseId }
                val liste = aktuelleListe(geloggt)
                val bloecke = baueBloecke(liste, detail.sets)
                // Das letzte Training vor dieser Session ändert sich währenddessen nicht — je Übung einmal laden.
                val vergleich = ladeVergleichsdaten(
                    exerciseIds = bloecke.map { it.planExercise.exercise.id },
                    vor = detail.session.startZeit,
                    lastHistoricSets = _uiState.value.lastHistoricSets,
                    previousSets = _uiState.value.previousSets,
                    davorSets = _uiState.value.davorSets,
                    bestWeights = _uiState.value.bestWeights,
                )
                val lastHistoricSets = vergleich.lastHistoricSets
                val previousSets = vergleich.previousSets
                val bestWeights = vergleich.bestWeights
                // Nur beim ersten Laden: eine noch laufende Pause weiterzählen.
                // Erst die Einstellung lesen: zwischen Anzeigen und Alarm darf nichts warten, sonst überholt ein Tipp ihn.
                val melden = trainingPreferencesRepository.sessionBenachrichtigungAktiv.first()
                val pause = if (_uiState.value.isLoading && !detail.session.istAbgeschlossen) {
                    trainingPreferencesRepository.pause(sessionId)?.takeIf { it.ende.isAfter(Instant.now()) }
                } else {
                    null
                }
                pause?.let { restTimerEnde = it.ende }
                _uiState.update {
                    it.copy(
                        planName = detail.session.planName,
                        startZeit = detail.session.startZeit,
                        bloecke = bloecke,
                        loggedSets = detail.sets,
                        lastHistoricSets = lastHistoricSets,
                        previousSets = previousSets,
                        davorSets = vergleich.davorSets,
                        istLeichteWoche = trainingPreferencesRepository.leichteWoche.first()?.contains(detail.session.startZeit) == true,
                        bestWeights = bestWeights,
                        isLoading = false,
                        isFinished = detail.session.istAbgeschlossen,
                        dauerSekunden = detail.session.dauerSekunden,
                        restTimer = pause?.let { p -> RestTimerState(p.uebung, p.gesamtSekunden, restSekunden(p.ende)) } ?: it.restTimer,
                    )
                }
                if (pause != null) {
                    if (melden) pausenAlarmPlaner.plane(pause.uebung, pause.ende)
                    startRestTimerTicks()
                }
            }
        }
    }

    /** Startliste aus dem Plan oder die gespeicherte Liste; geloggte Sätze ohne Zeile bekommen eine aktive Zeile. */
    private fun aktuelleListe(geloggteIds: List<Long>): List<UebungsSlot> {
        val basis = slots ?: UebungsListe.ausPlan(planBasis.map { it.exercise.id to it.id })
        return UebungsListe.abgleichen(basis, geloggteIds)
    }

    private fun baueBloecke(liste: List<UebungsSlot>, saetze: List<SetEntry>): List<UebungsBlock> {
        val alle = bekannteUebungen + _uiState.value.alleUebungen.associateBy { it.id }
        return liste.mapIndexedNotNull { index, slot ->
            val exercise = alle[slot.exerciseId] ?: return@mapIndexedNotNull null
            val plan = planBasis.firstOrNull { it.id == slot.planExerciseId }
            val planExercise = plan?.copy(exercise = exercise)
                ?: PlanExercise(id = -slot.exerciseId, planId = 0, exercise = exercise, reihenfolge = index)
            UebungsBlock(planExercise, slot.status, slot.ersetztDurch?.let { alle[it]?.name?.let(::standardText) })
        }.also { bloecke -> bloecke.forEach { b -> if (b.planExercise.exercise.id !in bekannteUebungen) bekannteUebungen[b.planExercise.exercise.id] = b.planExercise.exercise } }
    }

    /** Blöcke neu bauen, sobald Übungsnamen nachgeladen sind (nur nach dem ersten Laden der Einheit). */
    private fun baueNeu() {
        val state = _uiState.value
        if (state.isLoading) return
        _uiState.update { it.copy(bloecke = baueBloecke(aktuelleListe(state.loggedSets.map { s -> s.exerciseId }), state.loggedSets)) }
    }

    private fun setzeListe(neu: List<UebungsSlot>) {
        slots = neu
        // Nicht abbrechbar: Wer direkt danach den Screen verlässt, soll die Änderung trotzdem behalten.
        viewModelScope.launch {
            withContext(NonCancellable) { trainingPreferencesRepository.speichereUebungsListe(sessionId, UebungsListe.kodieren(neu)) }
        }
        val sets = _uiState.value.loggedSets
        _uiState.update { it.copy(bloecke = baueBloecke(neu, sets)) }
    }

    private fun meldeAktion(text: String, rueckgaengig: Boolean) {
        _uiState.update { it.copy(uebungsAktion = UebungsAktion(++aktionsZaehler, text, rueckgaengig)) }
    }

    private fun aenderung(neu: Exercise, vorher: List<UebungsSlot>, ergebnis: UebungsAenderung, text: String) {
        when (ergebnis) {
            is UebungsAenderung.SchonVorhanden -> {
                val name = standardText(neu.name)
                meldeAktion(
                    if (ergebnis.slot.status == UebungsStatus.ENTFERNT) {
                        tr("$name ist entfernt. Ein neuer Satz macht sie wieder aktiv.", "$name is removed. A new set makes it active again.")
                    } else {
                        tr("$name ist schon in dieser Einheit", "$name is already in this workout")
                    },
                    rueckgaengig = false,
                )
                _uiState.update { it.copy(sprungZiel = SprungZiel(aktionsZaehler, ergebnis.slot.exerciseId)) }
            }
            is UebungsAenderung.Geaendert -> {
                vorAktion = vorher
                setzeListe(ergebnis.liste)
                meldeAktion(text, rueckgaengig = true)
            }
        }
    }

    /** Aktuelle Liste (auch wenn noch nie geändert) — Grundlage jeder Änderung. */
    private fun jetzigeListe(): List<UebungsSlot> = aktuelleListe(_uiState.value.loggedSets.map { it.exerciseId })

    /** Tauschen: gilt nur für diese Einheit, jederzeit; geloggte Sätze bleiben bei der alten Übung. */
    fun tauscheUebung(alt: Exercise, neu: Exercise) {
        viewModelScope.launch {
            bekannteUebungen[neu.id] = neu
            val state = _uiState.value
            val saetze = state.setsFor(alt.id).size
            val vorher = jetzigeListe()
            val ergebnis = UebungsListe.tauschen(vorher, alt.id, neu.id, hatSaetze = saetze > 0)
            if (ergebnis is UebungsAenderung.Geaendert) {
                val vergleich = ladeVergleichsdaten(listOf(neu.id), state.startZeit ?: Instant.now(), state.lastHistoricSets, state.previousSets, state.davorSets, state.bestWeights)
                _uiState.update { it.copy(lastHistoricSets = vergleich.lastHistoricSets, previousSets = vergleich.previousSets, davorSets = vergleich.davorSets, bestWeights = vergleich.bestWeights) }
            }
            aenderung(
                neu, vorher, ergebnis,
                tr("${standardText(alt.name)} durch ${standardText(neu.name)} ersetzt", "Replaced ${standardText(alt.name)} with ${standardText(neu.name)}") + if (saetze > 0) tr(", ${saetze.saetzeMitVerb("bleibt", "bleiben")} bei ${standardText(alt.name)}", ", ${saetze.saetzeMitVerb("stays", "stay")} with ${standardText(alt.name)}") else "",
            )
        }
    }

    /** Entfernen: ohne Sätze verschwindet die Übung, mit Sätzen bleibt sie als kompakte Zeile (die Oberfläche fragt vorher). */
    fun entferneUebung(uebung: Exercise) {
        val saetze = _uiState.value.setsFor(uebung.id).size
        val vorher = jetzigeListe()
        vorAktion = vorher
        setzeListe(UebungsListe.entfernen(vorher, uebung.id, hatSaetze = saetze > 0))
        meldeAktion(
            tr("${standardText(uebung.name)} aus der Einheit entfernt", "Removed ${standardText(uebung.name)} from the workout") + if (saetze > 0) ", ${saetze.saetzeMitVerb(tr("bleibt", "stays"), tr("bleiben", "stay"))}" else "",
            rueckgaengig = true,
        )
    }

    /** Hinzufügen hinter [nach] (null = an erster Stelle). */
    fun fuegeUebungHinzu(neu: Exercise, nach: Long?) {
        viewModelScope.launch {
            bekannteUebungen[neu.id] = neu
            val state = _uiState.value
            val vorher = jetzigeListe()
            val ergebnis = UebungsListe.hinzufuegen(vorher, neu.id, nach)
            if (ergebnis is UebungsAenderung.Geaendert) {
                val vergleich = ladeVergleichsdaten(listOf(neu.id), state.startZeit ?: Instant.now(), state.lastHistoricSets, state.previousSets, state.davorSets, state.bestWeights)
                _uiState.update { it.copy(lastHistoricSets = vergleich.lastHistoricSets, previousSets = vergleich.previousSets, davorSets = vergleich.davorSets, bestWeights = vergleich.bestWeights) }
            }
            aenderung(neu, vorher, ergebnis, tr("${standardText(neu.name)} hinzugefügt", "Added ${standardText(neu.name)}"))
        }
    }

    /** „Übung abschließen“: Satzformular weg, Sätze bleiben (mit „Rückgängig“). */
    fun schliesseUebungAb(uebung: Exercise) = schliesseAb(uebung, tr("${standardText(uebung.name)} abgeschlossen", "${standardText(uebung.name)} completed"))

    private fun schliesseAb(uebung: Exercise, text: String) {
        val vorher = jetzigeListe()
        vorAktion = vorher
        setzeListe(UebungsListe.abschliessen(vorher, uebung.id))
        meldeAktion(text, rueckgaengig = true)
    }

    /** „Rückgängig“ stellt die Liste vor der letzten Änderung her; Übungen mit bereits geloggten Sätzen bleiben sichtbar. */
    fun macheUebungsAktionRueckgaengig() {
        val vorher = vorAktion ?: return
        vorAktion = null
        _uiState.update { it.copy(uebungsAktion = null) }
        val geloggteIds = _uiState.value.loggedSets.map { it.exerciseId }
        setzeListe(UebungsListe.abgleichen(vorher, geloggteIds))
    }

    /** Nach dem Sprung vergessen, sonst springt der Bildschirm nach dem Drehen noch einmal dorthin. */
    fun clearSprungZiel(nummer: Long) {
        _uiState.update { if (it.sprungZiel?.nummer == nummer) it.copy(sprungZiel = null) else it }
    }

    fun clearUebungsAktion() {
        _uiState.update { it.copy(uebungsAktion = null) }
    }

    private class Vergleich(
        val lastHistoricSets: Map<Long, SetEntry>,
        val previousSets: Map<Long, List<SetEntry>>,
        val davorSets: Map<Long, List<SetEntry>>,
        val bestWeights: Map<Long, Double?>,
    )

    private suspend fun ladeVergleichsdaten(
        exerciseIds: List<Long>,
        vor: Instant,
        lastHistoricSets: Map<Long, SetEntry>,
        previousSets: Map<Long, List<SetEntry>>,
        davorSets: Map<Long, List<SetEntry>>,
        bestWeights: Map<Long, Double?>,
    ): Vergleich {
        var letzte = lastHistoricSets
        var vorher = previousSets
        var davor = davorSets
        var best = bestWeights
        // Bewusst leichte Trainings sind keine Vorlage: sonst ginge es danach vom leichten Gewicht aus weiter.
        val leicht = trainingPreferencesRepository.leichteWoche.first()
        suspend fun normalesVorher(id: Long, vorZeit: Instant, ohne: Long): List<SetEntry> {
            var saetze = workoutSessionRepository.getPreviousSessionSets(id, vorZeit, ohne)
            while (leicht != null && saetze.isNotEmpty()) {
                val einheit = workoutSessionRepository.getSession(saetze.first().sessionId) ?: break
                if (einheit.startZeit !in leicht) break
                saetze = workoutSessionRepository.getPreviousSessionSets(id, einheit.startZeit, einheit.id)
            }
            return saetze
        }
        for (id in exerciseIds) {
            if (!geladeneVergleiche.add(id)) continue
            workoutSessionRepository.getLastSetForExercise(id)?.let { letzte = letzte + (id to it) }
            val letztes = normalesVorher(id, vor, sessionId)
            vorher = vorher + (id to letztes)
            letztes.minByOrNull { it.timestamp }?.let {
                davor = davor + (id to normalesVorher(id, it.timestamp, it.sessionId))
            }
            best = best + (id to workoutSessionRepository.getBestWeight(id, sessionId))
        }
        return Vergleich(letzte, vorher, davor, best)
    }

    // Hier statt am Knopf: nach dem Wechsel läge der zweite Tipp sonst auf dem Knopf der nächsten Übung.
    private val satzSperre = DoppeltippSperre()

    fun logSet(
        planExercise: PlanExercise,
        gewichtKg: Double,
        wiederholungen: Int,
        rpe: Double?,
        rir: Int?,
        satzTyp: SatzTyp = SatzTyp.NORMAL,
        dauerSekunden: Int? = null,
        onGespeichert: (SetEntry) -> Unit = {},
    ) {
        if (!satzSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            val exerciseId = planExercise.exercise.id
            val status = _uiState.value.bloecke.firstOrNull { it.planExercise.exercise.id == exerciseId }?.status
            // Der erste neue Satz einer entfernten oder ersetzten Übung macht sie wieder aktiv (eine abgeschlossene nicht).
            if (status == UebungsStatus.ENTFERNT || status == UebungsStatus.ERSETZT) {
                setzeListe(UebungsListe.aktivieren(jetzigeListe(), exerciseId))
            }
            val rundenVorher = _uiState.value.supersatzRunden(exerciseId)
            val arbeitssaetzeVorher = _uiState.value.setsFor(exerciseId).count { it.satzTyp.zaehltFuerVolumen }

            // Bisherige Bestwerte VOR dem neuen Satz erfassen (abgeschlossene Trainings plus
            // die laufende Session) — nur Satz-Typen mit zaehltFuerPr dienen als Vergleichsbasis.
            val bisherigeSaetze = workoutSessionRepository.getSetsForExerciseIncluding(exerciseId, sessionId)
                .filter { it.satzTyp.zaehltFuerPr }
            val bisherigesMaxGewicht = bisherigeSaetze.maxOfOrNull { it.gewichtKg }

            val neuerSatz = SetEntry(
                sessionId = sessionId,
                exerciseId = exerciseId,
                exerciseName = planExercise.exercise.name,
                satzNummer = SatzNummern.naechste(_uiState.value.setsFor(exerciseId)),
                gewichtKg = gewichtKg,
                wiederholungen = wiederholungen,
                rpe = rpe,
                rir = rir,
                supersatzGruppe = planExercise.supersatzGruppe,
                satzTyp = satzTyp,
                dauerSekunden = dauerSekunden,
            )
            val neueId = workoutSessionRepository.logSet(neuerSatz)
            onGespeichert(neuerSatz.copy(id = neueId))
            if (status != UebungsStatus.FERTIG &&
                UebungsListe.erreichtZiel(planExercise.zielSaetze, arbeitssaetzeVorher, satzTyp.zaehltFuerVolumen)
            ) {
                schliesseAb(planExercise.exercise, tr("${standardText(planExercise.exercise.name)}: Ziel erreicht, abgeschlossen", "${standardText(planExercise.exercise.name)}: goal reached, completed"))
            }

            // Der allererste Satz einer Übung hat keine Vergleichsbasis — sonst wäre er
            // technisch immer ein "Rekord", was nichtssagend wäre.
            if (satzTyp.zaehltFuerPr && bisherigesMaxGewicht != null) {
                val gewichtsPr = Rekordregel.istHoechstgewicht(gewichtKg, bisherigeSaetze)
                val staerksterSatz = Rekordregel.istStaerksterSatz(gewichtKg, wiederholungen, bisherigeSaetze, dauerSekunden)
                if (gewichtsPr || staerksterSatz) {
                    val pr = NeuerPersonalRecord(planExercise.exercise.name, gewichtsPr, staerksterSatz)
                    _uiState.update {
                        it.copy(neuerPr = pr, sessionPrs = it.sessionPrs + pr)
                    }
                }
            }
            if (satzTyp.zaehltFuerPr) {
                val neuesMaximum = maxOf(bisherigesMaxGewicht ?: gewichtKg, gewichtKg)
                _uiState.update {
                    it.copy(bestWeights = it.bestWeights + (exerciseId to neuesMaximum))
                }
            }

            // Plan-Pause, sonst die Standard-Pause aus den Einstellungen (0 = aus); nach Aufwärmsätzen keine Pause,
            // ebenso nicht nach dem Satz, der die letzte offene Übung abschließt (danach kommt nichts mehr).
            val nochOffen = jetzigeListe().any { it.status == UebungsStatus.AKTIV }
            // Im Supersatz kommt die Pause erst nach der ganzen Runde; bis dahin geht es direkt zur Partnerübung.
            val supersatz = if (satzTyp == SatzTyp.AUFWAERMSATZ) {
                null
            } else {
                _uiState.value.supersatzSchritt(exerciseId, rundenVorher + if (satzTyp.zaehltFuerPr) 1 else 0)
            }
            supersatz?.let { schritt ->
                _uiState.update { it.copy(sprungZiel = SprungZiel(++aktionsZaehler, schritt.naechsteId)) }
            }
            if (supersatz?.pause == false) {
                skipRestTimer()
            } else if (satzTyp != SatzTyp.AUFWAERMSATZ && nochOffen) {
                val geplant = if (planExercise.supersatzGruppe != null) _uiState.value.supersatzPause(planExercise.supersatzGruppe) else planExercise.pausenSekunden
                val pause = geplant?.takeIf { it > 0 }
                    ?: trainingPreferencesRepository.standardPauseSekunden.first()
                if (pause > 0) startRestTimer(standardText(planExercise.exercise.name), pause)
            }
        }
    }

    private fun startRestTimer(exerciseName: String, sekunden: Int) {
        val ende = Instant.now().plusSeconds(sekunden.toLong())
        restTimerEnde = ende
        _uiState.update {
            it.copy(restTimer = RestTimerState(exerciseName, gesamtSekunden = sekunden, verbleibendSekunden = sekunden))
        }
        if (benachrichtigungAktiv) pausenAlarmPlaner.plane(exerciseName, ende) else pausenAlarmPlaner.abbrechen()
        merkePause()
        startRestTimerTicks()
    }

    private fun merkePause() {
        val timer = _uiState.value.restTimer
        val ende = restTimerEnde
        val pause = if (timer != null && ende != null) GespeichertePause(ende, timer.gesamtSekunden, timer.exerciseName) else null
        // Nicht abbrechbar, wie die Übungsliste: auch wenn der Screen gleich verlassen wird.
        viewModelScope.launch { withContext(NonCancellable) { trainingPreferencesRepository.speicherePause(sessionId, pause) } }
    }

    /** Aufgerundet, damit direkt nach dem Start „1:30“ und nicht „1:29“ erscheint. */
    private fun restSekunden(ende: Instant): Int =
        ((Duration.between(Instant.now(), ende).toMillis().coerceAtLeast(0) + 999) / 1000).toInt()

    private fun startRestTimerTicks() {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            while (true) {
                val ende = restTimerEnde ?: return@launch
                val restSekunden = restSekunden(ende)
                _uiState.update { state ->
                    state.copy(restTimer = state.restTimer?.copy(verbleibendSekunden = restSekunden))
                }
                if (restSekunden == 0) {
                    pausenAlarmPlaner.abbrechen()
                    _uiState.value.restTimer?.let { timer ->
                        if (benachrichtigungAktiv) sessionNotifier.pauseVorbei(timer.exerciseName, ende.toEpochMilli())
                    }
                    return@launch
                }
                delay(250)
            }
        }
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        restTimerEnde = null
        pausenAlarmPlaner.abbrechen()
        _uiState.update { it.copy(restTimer = null) }
        merkePause()
    }

    /** [sekunden] > 0 verlängert (auch einen abgelaufenen Timer ab jetzt), < 0 verkürzt; bis „jetzt“ ist die Pause vorbei. */
    fun extendRestTimer(sekunden: Int = 30) {
        val timer = _uiState.value.restTimer ?: return
        val jetzt = Instant.now()
        val basis = if (sekunden > 0) maxOf(restTimerEnde ?: jetzt, jetzt) else restTimerEnde ?: jetzt
        val neueEnde = maxOf(basis.plusSeconds(sekunden.toLong()), jetzt)
        restTimerEnde = neueEnde
        _uiState.update {
            it.copy(restTimer = timer.copy(gesamtSekunden = (timer.gesamtSekunden + sekunden).coerceAtLeast(1)))
        }
        if (benachrichtigungAktiv) pausenAlarmPlaner.plane(timer.exerciseName, neueEnde) else pausenAlarmPlaner.abbrechen()
        merkePause()
        startRestTimerTicks()
    }

    fun clearNeuerPr() {
        _uiState.update { it.copy(neuerPr = null) }
    }

    /** Bearbeiten-Dialog der Satzzeile. */
    fun aendereSatz(set: SetEntry) {
        viewModelScope.launch { workoutSessionRepository.updateSet(set) }
    }

    /** Die Berechtigungsfrage kommt einmal pro Installation — beim Stellen merken, nicht erst bei der Antwort. */
    fun benachrichtigungGefragt() {
        viewModelScope.launch { trainingPreferencesRepository.markiereBenachrichtigungGefragt() }
    }

    fun deleteSet(set: SetEntry) {
        viewModelScope.launch {
            workoutSessionRepository.deleteSet(set)
            meldeSatzAktion(SatzAktion.Art.GELOESCHT, set)
        }
    }

    /** Wischen nach rechts: derselbe Satz noch einmal, mit Pausentimer und Rekord-Prüfung wie beim Loggen. */
    fun dupliziereSatz(set: SetEntry) {
        val planExercise = _uiState.value.planExercises.firstOrNull { it.exercise.id == set.exerciseId } ?: return
        logSet(planExercise, set.gewichtKg, set.wiederholungen, set.rpe, set.rir, set.satzTyp, set.dauerSekunden) { neuerSatz ->
            meldeSatzAktion(SatzAktion.Art.DUPLIZIERT, neuerSatz)
        }
    }

    /** „Rückgängig“: gelöschten Satz mit seiner alten ID und Nummer zurückholen bzw. das Duplikat löschen. */
    fun macheSatzAktionRueckgaengig() {
        val aktion = _uiState.value.satzAktion ?: return
        _uiState.update { it.copy(satzAktion = null) }
        viewModelScope.launch {
            when (aktion.art) {
                SatzAktion.Art.GELOESCHT -> workoutSessionRepository.logSet(aktion.satz)
                SatzAktion.Art.DUPLIZIERT -> workoutSessionRepository.deleteSet(aktion.satz)
            }
        }
    }

    private var satzAktionZaehler = 0L

    private fun meldeSatzAktion(art: SatzAktion.Art, satz: SetEntry) {
        _uiState.update { it.copy(satzAktion = SatzAktion(++satzAktionZaehler, art, satz)) }
    }

    fun clearSatzAktion() {
        _uiState.update { it.copy(satzAktion = null) }
    }

    /** Antwort „Aufwärmsatz“ auf den Hinweis: Typ ändern, Trends und Zusammenfassung rechnen neu. */
    fun markiereAlsAufwaermsaetze(saetze: List<SetEntry>) {
        viewModelScope.launch {
            saetze.forEach { workoutSessionRepository.updateSet(it.copy(satzTyp = SatzTyp.AUFWAERMSATZ)) }
        }
    }

    /** Antwort „Nein“: diese Sätze sind Arbeitssätze, der Hinweis kommt für sie nicht wieder. */
    fun bestaetigeArbeitssaetze(saetze: List<SetEntry>) {
        viewModelScope.launch {
            trainingPreferencesRepository.bestaetigeArbeitssaetze(saetze.map(AufwaermErkennung::schluessel).toSet())
        }
    }

    /** Ein Training ohne Sätze wird nicht gespeichert — es verfälschte sonst Historie und Serie. */
    fun discardSession(onDiscarded: () -> Unit) {
        skipRestTimer()
        viewModelScope.launch {
            workoutSessionRepository.deleteSessions(listOf(sessionId))
            onDiscarded()
        }
    }

    fun finishSession(notizen: String?) {
        skipRestTimer()
        viewModelScope.launch {
            // Rekorde der Zusammenfassung aus dem Endstand der Sätze statt aus den Meldungen
            // unterwegs — gelöschte oder als Aufwärmsatz markierte Sätze zählen so nicht mehr.
            val aktuelleSets = _uiState.value.loggedSets
            val uebungen = aktuelleSets.map { it.exerciseId }.distinct()
            val vergleichsSaetze = uebungen.flatMap { workoutSessionRepository.getSetsForExerciseIncluding(it, sessionId) }
            val rekorde = SessionRecords.fuer(sessionId, vergleichsSaetze)
                .map { NeuerPersonalRecord(it.exerciseName, gewichtsPr = it.gewichtKg != null, staerksterSatz = it.staerksterSatz != null) }
            val arbeitssaetze = aktuelleSets.count { it.satzTyp.zaehltFuerVolumen }
            val abschluss = workoutSessionRepository.getSession(sessionId)?.let {
                motivationQuelle.abschluss(it, aktuelleSets)
            }
            val bekannte = bekannteUebungen + _uiState.value.alleUebungen.associateBy { it.id }
            val ausgelasseneIds = uebungen.filter { id ->
                val ex = bekannte[id]
                ex != null && (ex.istZeitbasiert || ex.kategorie == ExerciseCategory.EIGENGEWICHT || ex.geraet == Geraet.KOERPERGEWICHT)
            }.toSet()
            _uiState.update {
                it.copy(
                    sessionPrs = rekorde,
                    xpGewonnen = abschluss?.xpGewonnen ?: Xp.einheit(arbeitssaetze, rekorde.size),
                    abschlussStand = abschluss,
                    rivalenVergleiche = Rivalen.uebungsVergleiche(vergleichsSaetze, sessionId, ausgelasseneIds),
                )
            }
            workoutSessionRepository.finishSession(sessionId, notizen)
            val neueErfolge = achievementSync.schalteNeueFrei()
            if (neueErfolge.isNotEmpty()) {
                _uiState.update { it.copy(neueErfolge = neueErfolge) }
            }
        }
    }

    /** Nach erteilter Berechtigung gibt es keinen Zustandswechsel, der neu posten würde. */
    fun onBenachrichtigungErlaubt() {
        val ziel = benachrichtigungsZiel(_uiState.value, benachrichtigungAktiv)
        zeigeBenachrichtigung(ziel)
        if (ziel is BenachrichtigungsZiel.Pause && ziel.ende.isAfter(Instant.now())) {
            pausenAlarmPlaner.plane(ziel.uebung, ziel.ende)
        }
    }

    private fun zeigeBenachrichtigung(ziel: BenachrichtigungsZiel?) {
        when (ziel) {
            null -> {
                pausenAlarmPlaner.abbrechen()
                sessionNotifier.beende()
            }
            is BenachrichtigungsZiel.Training -> sessionNotifier.zeigeTraining(ziel.titel, ziel.start)
            is BenachrichtigungsZiel.Pause -> sessionNotifier.zeigePause(ziel.titel, ziel.uebung, ziel.ende)
        }
    }

    private fun benachrichtigungsZiel(state: ActiveSessionUiState, aktiv: Boolean): BenachrichtigungsZiel? {
        val start = state.startZeit
        if (!aktiv || state.isLoading || state.isFinished || start == null) return null
        val titel = state.planName?.let(::planText) ?: tr("Training", "Workout")
        val timer = state.restTimer
        val ende = restTimerEnde
        return if (timer != null && !timer.istAbgelaufen && ende != null) {
            BenachrichtigungsZiel.Pause(titel, timer.exerciseName, ende)
        } else {
            BenachrichtigungsZiel.Training(titel, start)
        }
    }

    // Verlassen des Screens (z. B. Zurück) entfernt die Benachrichtigung — sie würde sonst
    // auf ein Training zeigen, das nicht mehr geöffnet ist. Der Alarm einer laufenden Pause bleibt gestellt.
    override fun onCleared() {
        sessionNotifier.beende()
    }

    private sealed interface BenachrichtigungsZiel {
        data class Training(val titel: String, val start: Instant) : BenachrichtigungsZiel
        data class Pause(val titel: String, val uebung: String, val ende: Instant) : BenachrichtigungsZiel
    }
}

