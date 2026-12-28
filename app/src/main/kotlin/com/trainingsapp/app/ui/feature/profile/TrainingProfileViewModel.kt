package com.trainingsapp.app.ui.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** Trainingsprofil bearbeiten; [profil] ist null, solange noch geladen wird. */
@HiltViewModel
class TrainingProfileViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
) : ViewModel() {

    private val speichern = Mutex()
    private val _profil = MutableStateFlow<TrainingProfile?>(null)
    val profil: StateFlow<TrainingProfile?> = _profil.asStateFlow()

    init {
        viewModelScope.launch {
            _profil.value = userProfileRepository.observeProfile().first()?.training ?: TrainingProfile()
        }
    }

    // Jede Auswahl wird sofort gespeichert — kein „Speichern“-Knopf, nichts geht verloren.
    private fun aendere(block: (TrainingProfile) -> TrainingProfile) {
        val aktuell = _profil.value ?: return
        val neu = block(aktuell)
        _profil.value = neu
        // Mutex + aktueller Stand statt `neu`: schnelle Taps können sonst in falscher
        // Reihenfolge fertig werden und einen älteren Stand zurückschreiben.
        viewModelScope.launch {
            speichern.withLock { _profil.value?.let { userProfileRepository.saveTrainingProfile(it) } }
        }
    }

    fun setZiel(ziel: TrainingsZiel) {
        aendere { it.copy(ziel = ziel) }
        if (ziel == TrainingsZiel.FUSSBALL_ATHLETIK) viewModelScope.launch { recompVorschlagen() }
    }

    /** Nur ein Vorschlag: Ein bereits gewähltes Ernährungsziel bleibt unangetastet. */
    private suspend fun recompVorschlagen() = speichern.withLock {
        val profil = userProfileRepository.observeProfile().first() ?: UserProfile()
        if (profil.aktivesZiel == null) userProfileRepository.saveProfile(profil.copy(aktivesZiel = Ernaehrungsziel.RECOMP))
    }

    fun setEinheiten(anzahl: Int) = aendere { it.copy(einheitenProWoche = anzahl) }
    fun setErfahrung(erfahrung: Trainingserfahrung) = aendere { it.copy(erfahrung = erfahrung) }
    fun setMinuten(minuten: Int) = aendere { it.copy(minutenProEinheit = minuten) }
    fun setAusruestung(ausruestung: Ausruestung) = aendere { it.copy(ausruestung = ausruestung) }
    fun toggleTag(tag: Weekday) = aendere {
        it.copy(bevorzugteTage = if (tag in it.bevorzugteTage) it.bevorzugteTage - tag else it.bevorzugteTage + tag)
    }
    fun toggleFussballTag(tag: Weekday) = aendere {
        it.copy(fussballTage = if (tag in it.fussballTage) it.fussballTage - tag else it.fussballTage + tag)
    }
    fun toggleFokus(gruppe: MuscleGroup) = aendere {
        it.copy(fokus = if (gruppe in it.fokus) it.fokus - gruppe else it.fokus + gruppe)
    }
}
