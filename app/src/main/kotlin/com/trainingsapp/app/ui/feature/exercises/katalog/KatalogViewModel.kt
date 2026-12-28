package com.trainingsapp.app.ui.feature.exercises.katalog

import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.katalog.KatalogQuelle
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.domain.katalog.KatalogEintrag
import com.trainingsapp.app.domain.katalog.KatalogMapping
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KatalogZeile(val eintrag: KatalogEintrag, val bereitsVorhanden: Boolean)

data class KatalogUiState(
    val laedt: Boolean = true,
    val suche: String = "",
    val gruppe: MuscleGroup? = null,
    val treffer: List<KatalogZeile> = emptyList(),
)

@HiltViewModel
class KatalogViewModel @Inject constructor(
    private val katalogQuelle: KatalogQuelle,
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val alle = MutableStateFlow<List<KatalogEintrag>?>(null)
    private val suche = MutableStateFlow("")
    private val gruppe = MutableStateFlow<MuscleGroup?>(null)

    val uiState: StateFlow<KatalogUiState> = combine(
        alle, suche, gruppe, exerciseRepository.observeAll(),
    ) { eintraege, such, grp, uebungen ->
        if (eintraege == null) return@combine KatalogUiState(laedt = true, suche = such, gruppe = grp)
        val vorhanden = uebungen.mapNotNull { it.katalogId }.toSet()
        val woerter = such.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        val treffer = eintraege.filter { e ->
            (grp == null || KatalogMapping.muskel(e.muscle).gruppe == grp) &&
                woerter.all { it in e.name.lowercase() }
        }.map { KatalogZeile(it, it.id in vorhanden) }
        KatalogUiState(laedt = false, suche = such, gruppe = grp, treffer = treffer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KatalogUiState())

    init {
        viewModelScope.launch { alle.value = katalogQuelle.eintraege() }
    }

    fun onSucheChange(value: String) {
        suche.value = value
    }

    fun onGruppeChange(value: MuscleGroup?) {
        gruppe.value = if (gruppe.value == value) null else value
    }

    /** Legt die Übung unter dem gewünschten Namen an. Liefert eine Fehlermeldung, falls der Name nicht geht. */
    fun hinzufuegen(eintrag: KatalogEintrag, name: String, onFertig: (fehler: String?) -> Unit) {
        val gewaehlt = name.trim()
        if (gewaehlt.isEmpty()) return onFertig(tr("Der Name darf nicht leer sein", "The name must not be empty"))
        viewModelScope.launch {
            val doppelt = exerciseRepository.observeAll().first()
                .any { it.name.trim().equals(gewaehlt, ignoreCase = true) }
            if (doppelt) return@launch onFertig(tr("Eine Übung mit diesem Namen gibt es schon", "An exercise with this name already exists"))
            exerciseRepository.upsert(KatalogMapping.zuUebung(eintrag, gewaehlt))
            onFertig(null)
        }
    }
}
