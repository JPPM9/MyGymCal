package com.trainingsapp.app.ui.feature.calories

import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.domain.calories.Trainingstage
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import java.time.LocalDate
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.di.ApplicationScope
import com.trainingsapp.app.domain.calories.CalorieCalibration
import com.trainingsapp.app.domain.calories.CalorieCalculator
import com.trainingsapp.app.domain.session.DoppeltippSperre
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CaloriesViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    trainingPlanRepository: TrainingPlanRepository,
    workoutSessionRepository: WorkoutSessionRepository,
    activityLogRepository: ActivityLogRepository,
    tagebuchRepository: TagebuchRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val form = MutableStateFlow(CaloriesForm())
    private val isLoading = MutableStateFlow(true)
    private val heute = MutableStateFlow(LocalDate.now())
    private var persistJob: Job? = null
    private var hasUnsavedChanges = false

    /** Übernommene Korrektur und das Tagebuch, gegen das ein neuer Vorschlag geprüft wird. */
    private class Stand(val kcal: Int?, val seit: LocalDate?, val basis: Int?)

    private class Anpassungsstand(val gespeichert: Stand, val tagebuch: Map<LocalDate, Double>, val vorher: Stand?)

    /** Stand vor dem letzten „Übernehmen“, solange dieser Bildschirm lebt. */
    private val vorher = MutableStateFlow<Stand?>(null)

    private val anpassungsstand = combine(
        userProfileRepository.observeProfile(),
        tagebuchRepository.observeTagessummen().map { tage -> tage.associate { it.datum to it.naehrwerte.kcal } },
        vorher,
    ) { profile, tagebuch, davor ->
        Anpassungsstand(Stand(profile?.kcalAnpassung, profile?.kcalAnpassungSeit, profile?.kcalAnpassungBasis), tagebuch, davor)
    }

    /** Beim Zurückkehren: neuer Tag, und das Formular darf nichts Neueres mit alten Werten überschreiben. */
    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
        ladeFremdeAenderungen()
    }

    // Import, Löschen oder Health Connect ändern das Profil hinter dem Formular.
    // shortcut: nur beim Zurückkehren; ein Abgleich, der bei schon offenem Rechner endet, zählt erst beim nächsten Mal.
    private fun ladeFremdeAenderungen() {
        if (isLoading.value) return
        val vorher = form.value
        viewModelScope.launch {
            val gespeichert = userProfileRepository.observeProfile().first()?.toForm() ?: CaloriesForm()
            // Verglichen wird das Gespeicherte: sonst würde eine halbe Eingabe wie „80,“ umgeschrieben.
            if (!hasUnsavedChanges && form.value == vorher && gespeichert != vorher.toProfile().toForm()) form.value = gespeichert
        }
    }

    // Trainingstage pro Woche und „heute Trainingstag?“ kommen aus Trainingsprofil, Plänen, Einheiten und Aktivitäten —
    // nicht aus dem Kalorien-Formular.
    private val trainingskontext = combine(
        userProfileRepository.observeProfile(),
        trainingPlanRepository.observeActivePlans(),
        workoutSessionRepository.observeCompletedSessions(),
        activityLogRepository.observeAll(),
        heute,
    ) { profile, plaene, sessions, geloggt, tag ->
        Trainingstage.kontext(
            profile?.training ?: TrainingProfile(),
            plaene,
            sessions,
            heute = tag,
            aktivitaetstage = geloggt.map { it.datum }.toSet(),
        )
    }

    val uiState: StateFlow<CaloriesUiState> = combine(
        form,
        userProfileRepository.observeActivities(),
        bodyMetricRepository.observeAll(),
        trainingskontext,
        anpassungsstand,
    ) { currentForm, activities, bodyMetrics, kontext, stand ->
        val profile = currentForm.toProfile().copy(kcalAnpassung = stand.gespeichert.kcal, kcalAnpassungBasis = stand.gespeichert.basis)
        val result = CalorieCalculator.calculate(profile, activities, kontext.trainingstageProWoche)
        val aktivesZiel = currentForm.aktivesZiel
        val empfehlung = result?.ziele?.firstOrNull { it.ziel == aktivesZiel }
        val calibration = if (result != null && empfehlung != null) {
            CalorieCalibration.calibrate(
                bodyMetrics,
                result.tdee.gesamtumsatz - result.tdee.anpassung,
                empfehlung.kalorien,
                stand.tagebuch,
                result.tdee.anpassung,
                stand.gespeichert.seit,
            )
        } else {
            null
        }
        // Die Vorschau rechnet wie später die Anzeige, also samt Untergrenze.
        val vorschlag = calibration?.empfohleneKcalAnpassung?.let { schritt ->
            val neu = profile.copy(kcalAnpassung = result!!.tdee.anpassung + schritt, kcalAnpassungBasis = null)
            CalorieCalculator.calculate(neu, activities, kontext.trainingstageProWoche)
                ?.ziele?.first { it.ziel == empfehlung!!.ziel }?.kalorien?.takeIf { it != empfehlung!!.kalorien }
        }
        CaloriesUiState(
            form = currentForm,
            activities = activities,
            result = result,
            calibration = calibration,
            vorschlagKalorien = vorschlag,
            kcalAnpassung = result?.tdee?.anpassung ?: 0,
            angepasstSeit = stand.gespeichert.seit,
            korrekturRuht = (stand.gespeichert.kcal ?: 0) != 0 && result != null && result.tdee.anpassung == 0,
            kannRueckgaengig = stand.vorher != null,
            heuteIstTrainingstag = kontext.heuteIstTrainingstag,
        )
    }.combine(isLoading) { state, loading -> state.copy(isLoading = loading) }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CaloriesUiState(),
    )

    init {
        viewModelScope.launch {
            // Formular einmalig aus der Datenbank befüllen; danach ist das Formular
            // die Quelle der Wahrheit und wird debounced zurückgespeichert.
            userProfileRepository.observeProfile().first()?.let { profile ->
                form.value = profile.toForm()
            }
            isLoading.value = false
        }
    }

    fun updateForm(transform: (CaloriesForm) -> CaloriesForm) {
        form.update(transform)
        schedulePersist()
    }

    fun onGeschlechtChange(value: Geschlecht) = updateForm { it.copy(geschlecht = value) }
    fun onBerufChange(value: BerufAktivitaet) = updateForm { it.copy(beruf = value) }

    /** Ziel-Auswahl ist ein diskreter Tap, kein Tippen — wird deshalb sofort
     * gespeichert statt über den 400ms-Debounce der Textfelder. */
    fun onZielAuswaehlen(ziel: Ernaehrungsziel) {
        form.update { it.copy(aktivesZiel = ziel) }
        schedulePersist(wartezeitMs = 0)
    }

    private fun schedulePersist(wartezeitMs: Long = 400) {
        hasUnsavedChanges = true
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(wartezeitMs)
            userProfileRepository.saveProfile(form.value.toProfile())
            hasUnsavedChanges = false
        }
    }

    override fun onCleared() {
        // Beim Verlassen des Screens (z. B. Tab-Wechsel) wird der debounced Save-Job
        // mit dem viewModelScope abgebrochen — ohne diesen Nachschlag gingen die
        // letzten Eingaben verloren. Der applicationScope überlebt das ViewModel.
        if (hasUnsavedChanges) {
            val snapshot = form.value
            applicationScope.launch { userProfileRepository.saveProfile(snapshot.toProfile()) }
        }
        super.onCleared()
    }

    private val tippSperre = DoppeltippSperre()

    private fun tippErlaubt() = tippSperre.erlaubt(SystemClock.elapsedRealtime())

    /** Sport steckt nicht in der Basis der Korrektur: Mit neuen Sportarten passt sie nicht mehr. */
    private fun verwerfeAnpassung() {
        // Auch ohne Korrektur: Ein „Rückgängig“ brächte sonst die alte zum neuen Beruf oder Sport zurück.
        val rueckgaengigOffen = vorher.value != null
        vorher.value = null
        viewModelScope.launch {
            if (!rueckgaengigOffen && (userProfileRepository.observeProfile().first()?.kcalAnpassung ?: 0) == 0) return@launch
            userProfileRepository.saveKalorienAnpassung(null, LocalDate.now())
        }
    }

    fun onVorschlagUebernehmen() {
        val stand = uiState.value
        val schritt = stand.calibration?.empfohleneKcalAnpassung ?: return
        if (stand.vorschlagKalorien == null || !tippErlaubt()) return
        viewModelScope.launch {
            val gespeichert = userProfileRepository.observeProfile().first() ?: return@launch
            vorher.value = Stand(gespeichert.kcalAnpassung, gespeichert.kcalAnpassungSeit, gespeichert.kcalAnpassungBasis)
            val basis = stand.result?.tdee?.let { it.alltagsUmsatz + it.schritteZuschlag }
            userProfileRepository.saveKalorienAnpassung(stand.kcalAnpassung + schritt, LocalDate.now(), basis)
        }
    }

    fun onAnpassungZuruecknehmen() {
        // Der Knopf bleibt an seiner Stelle: Ein Doppeltipp darf nicht erst zurücknehmen und dann ganz entfernen.
        if (!tippErlaubt()) return
        val davor = vorher.value
        vorher.value = null
        viewModelScope.launch {
            // Ohne gemerkten Stand: Korrektur weg, und was unter ihr gemessen wurde, zählt nicht mehr.
            userProfileRepository.saveKalorienAnpassung(davor?.kcal, if (davor != null) davor.seit else LocalDate.now(), davor?.basis)
        }
    }

    fun addActivity(sportart: Sportart, stundenProWoche: Double, intensitaet: Intensitaet) {
        verwerfeAnpassung()
        viewModelScope.launch {
            userProfileRepository.upsertActivity(
                ActivityEntry(sportart = sportart, stundenProWoche = stundenProWoche, intensitaet = intensitaet),
            )
        }
    }

    fun deleteActivity(entry: ActivityEntry) {
        verwerfeAnpassung()
        viewModelScope.launch { userProfileRepository.deleteActivity(entry) }
    }
}
