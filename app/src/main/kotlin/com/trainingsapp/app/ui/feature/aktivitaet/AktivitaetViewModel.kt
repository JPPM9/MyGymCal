package com.trainingsapp.app.ui.feature.aktivitaet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.domain.session.DoppeltippSperre
import android.os.SystemClock
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Speichern und Löschen für [AktivitaetEditor] — von Tagebuch, Start und Historie gleich benutzt. */
@HiltViewModel
class AktivitaetViewModel @Inject constructor(
    private val repository: ActivityLogRepository,
    userProfileRepository: UserProfileRepository,
) : ViewModel() {

    /** Körpergewicht aus dem Profil für die kcal-Schätzung; null, solange keins eingetragen ist. */
    val gewichtKg: StateFlow<Double?> = userProfileRepository.observeProfile().map { it?.gewichtKg }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Ein Doppeltipp auf „Speichern“ würde sonst zwei Einträge anlegen. */
    private val speicherSperre = DoppeltippSperre()

    fun speichere(aktivitaet: Aktivitaet) {
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch { repository.speichere(aktivitaet) }
    }

    fun loesche(id: Long) {
        viewModelScope.launch { repository.loesche(id) }
    }
}
