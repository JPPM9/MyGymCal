package com.trainingsapp.app.ui.feature.plans.suggestions

import com.trainingsapp.app.domain.equipment.OrtRegeln
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.LocationRepository
import com.trainingsapp.app.domain.plans.TrainingsTempoQuelle
import com.trainingsapp.app.domain.plans.TrainingsTempo
import com.trainingsapp.app.domain.plans.Tempo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.domain.plans.PlanRecommender
import com.trainingsapp.app.domain.plans.PlanUebernahme
import com.trainingsapp.app.domain.plans.PlanVorschlag
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PlanSuggestionsUiState {
    data object Loading : PlanSuggestionsUiState
    data class Success(
        val profil: TrainingProfile,
        val vorschlaege: List<PlanVorschlag>,
        /** Für den Hinweis, wenn neue Pläne auf bereits belegte Wochentage fallen. */
        val bestehendePlaene: List<TrainingPlan>,
        /** Name des gewählten Orts, falls er die Ausrüstung im Profil ersetzt hat. */
        val ortName: String? = null,
        /** Grundlage der Dauer-Schätzung: Richtwerte oder das eigene Tempo. */
        val tempo: Tempo = TrainingsTempo.RICHTWERT,
        val uebernimmt: Boolean = false,
    ) : PlanSuggestionsUiState
}

@HiltViewModel
class PlanSuggestionsViewModel @Inject constructor(
    userProfileRepository: UserProfileRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    tempoQuelle: TrainingsTempoQuelle,
    locationRepository: LocationRepository,
    trainingPreferencesRepository: TrainingPreferencesRepository,
    private val planUebernahme: PlanUebernahme,
) : ViewModel() {

    private val uebernimmt = MutableStateFlow(false)

    // Der gewählte Ort ersetzt die Ausrüstung aus dem Trainingsprofil — er weiß genauer, was da ist.
    private val aktuellerOrt = combine(
        locationRepository.observeAll(),
        trainingPreferencesRepository.aktuellerOrtId,
    ) { orte, id -> orte.firstOrNull { it.id == id } }

    val uiState: StateFlow<PlanSuggestionsUiState> = combine(
        userProfileRepository.observeProfile(),
        trainingPlanRepository.observeActivePlans(),
        tempoQuelle.observe(),
        aktuellerOrt,
        uebernimmt,
    ) { profile, plaene, tempo, ort, laeuft ->
        val basis = profile?.training ?: TrainingProfile()
        val profil = if (ort != null) basis.copy(ausruestung = OrtRegeln.ausruestung(ort)) else basis
        PlanSuggestionsUiState.Success(
            profil = profil,
            vorschlaege = PlanRecommender.vorschlaege(profil, tempo),
            bestehendePlaene = plaene,
            ortName = ort?.name,
            tempo = tempo,
            uebernimmt = laeuft,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlanSuggestionsUiState.Loading,
    )

    fun uebernehmen(vorschlag: PlanVorschlag, ersetzen: Boolean, altePlaeneArchivieren: Boolean, onDone: () -> Unit) {
        if (uebernimmt.value) return
        uebernimmt.value = true
        viewModelScope.launch {
            try {
                planUebernahme.uebernehmen(vorschlag, ersetzen, altePlaeneArchivieren)
                onDone()
            } finally {
                uebernimmt.value = false
            }
        }
    }
}
