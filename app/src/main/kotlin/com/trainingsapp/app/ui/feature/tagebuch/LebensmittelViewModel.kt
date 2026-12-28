package com.trainingsapp.app.ui.feature.tagebuch

import kotlinx.coroutines.flow.first
import com.trainingsapp.app.domain.nutrition.Barcode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.os.SystemClock
import com.trainingsapp.app.data.katalog.LebensmittelSuchdienst
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte
import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.domain.nutrition.KatalogLebensmittel
import com.trainingsapp.app.domain.nutrition.LebensmittelSuche
import com.trainingsapp.app.domain.nutrition.SuchIndex
import com.trainingsapp.app.domain.session.DoppeltippSperre
import com.trainingsapp.app.domain.nutrition.Tagebuch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/** Eine Zeile der Auswahl: ein bekanntes Lebensmittel (eigenes oder aus dem Katalog) mit einer Vorschlagsmenge. */
data class LebensmittelZeile(
    val lebensmittel: Lebensmittel,
    val vorschlag: Menge,
)

data class LebensmittelUiState(
    /** Die Anfrage, zu der [treffer] gehört (nach der Tipp-Pause) — nicht der Text im Eingabefeld. */
    val suche: String = "",
    val laedt: Boolean = true,
    val treffer: List<LebensmittelZeile> = emptyList(),
    val favoriten: List<LebensmittelZeile> = emptyList(),
    val zuletzt: List<LebensmittelZeile> = emptyList(),
    /** Die Anfrage ist zu kurz für eine Suche. */
    val zuKurz: Boolean = false,
    /** Treffer nach Proteinanteil statt nach Namensgüte. */
    val nachProtein: Boolean = false,
) {
    val sucht: Boolean get() = suche.isNotBlank()
}

@HiltViewModel
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LebensmittelViewModel @Inject constructor(
    private val tagebuchRepository: TagebuchRepository,
    private val suchdienst: LebensmittelSuchdienst,
) : ViewModel() {

    private val eingabe = MutableStateFlow("")
    private val nachProtein = MutableStateFlow(false)

    // Der Index entsteht einmal im Hintergrund (meist schon beim Öffnen des Tagebuchs); bis dahin zeigt die Suche „wird geladen“.
    private val index = MutableStateFlow(suchdienst.bereit)

    private data class Suchergebnis(val anfrage: String, val treffer: List<LebensmittelZeile>, val zuKurz: Boolean, val nachProtein: Boolean = false)

    /**
     * Die Suche läuft nach einer kurzen Tipp-Pause auf einem Hintergrund-Thread; eine neuere Eingabe bricht eine
     * noch laufende Suche ab. Der Hauptthread bleibt frei, das Eingabefeld hält seinen Text selbst.
     */
    private val suchergebnis: Flow<Suchergebnis> = combine(
        eingabe.debounce { if (it.isBlank()) 0L else TIPP_PAUSE_MS },
        index,
        tagebuchRepository.observeLebensmittel(),
        nachProtein,
    ) { anfrage, idx, eigene, protein -> { suche(anfrage, idx, eigene, protein) } }
        .mapLatest { rechnen -> withContext(Dispatchers.Default) { rechnen() } }

    private val vorgaben: Flow<Pair<List<LebensmittelZeile>, List<LebensmittelZeile>>> = combine(
        tagebuchRepository.observeLebensmittel(), tagebuchRepository.observeZuletzt(),
    ) { eigene, zuletzt ->
        val favoriten = eigene.filter { it.istFavorit }.map { LebensmittelZeile(it, Mengen.vorschlag(it)) }
        val zuletztGegessen = Tagebuch.zuletztGegessen(zuletzt).map { eintrag ->
            val bekannt = eintrag.lebensmittelId?.let { id -> eigene.firstOrNull { it.id == id } }
            if (bekannt != null) {
                // Dieselbe Menge wie zuletzt, sofern die Einheit noch existiert; sonst der übliche Vorschlag.
                val menge = Menge(eintrag.menge, eintrag.einheit)
                LebensmittelZeile(bekannt, if (Mengen.gramm(menge, bekannt) != null) menge else Mengen.vorschlag(bekannt))
            } else {
                LebensmittelZeile(ausEintrag(eintrag), Menge(eintrag.gramm, Mengen.GRAMM))
            }
        }
        favoriten to zuletztGegessen
    }

    val uiState: StateFlow<LebensmittelUiState> = combine(suchergebnis, index, vorgaben) { ergebnis, idx, (favoriten, zuletzt) ->
        LebensmittelUiState(ergebnis.anfrage, idx == null, ergebnis.treffer, favoriten, zuletzt, ergebnis.zuKurz, ergebnis.nachProtein)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LebensmittelUiState())

    init {
        viewModelScope.launch { index.value = suchdienst.index() }
    }

    fun onSucheChange(value: String) {
        eingabe.value = value
    }

    fun onNachProteinChange(an: Boolean) {
        nachProtein.value = an
    }

    private fun suche(anfrage: String, idx: SuchIndex<KatalogLebensmittel>?, eigene: List<Lebensmittel>, protein: Boolean): Suchergebnis {
        if (anfrage.isBlank()) return Suchergebnis(anfrage, emptyList(), zuKurz = false, nachProtein = protein)
        if (LebensmittelSuche.normalisiere(anfrage).trim().length < MIN_ZEICHEN) return Suchergebnis(anfrage, emptyList(), zuKurz = true, nachProtein = protein)
        // Eigene Lebensmittel stehen vor dem Katalog; was schon als eigene Zeile existiert, fehlt im Katalog-Teil.
        val vorhandeneIds = eigene.mapNotNull { it.katalogId }.toSet()
        val eigeneTreffer = LebensmittelSuche.suche(anfrage, eigene, { it.name }, max = if (protein) Int.MAX_VALUE else 15)
            .map { LebensmittelZeile(it, Mengen.vorschlag(it)) }
        // Nach Protein wird über alle Treffer sortiert und erst danach gekürzt.
        val katalogTreffer = idx?.suche(anfrage, max = if (protein) Int.MAX_VALUE else 60).orEmpty()
            .filter { it.id !in vorhandeneIds }
            .map { it.alsLebensmittel() }
        val katalog = (if (protein) katalogTreffer.sortedByDescending { Tagebuch.proteinAnteil(it.je100g) } else katalogTreffer)
            .take(40)
            .map { LebensmittelZeile(it, Mengen.vorschlag(it)) }
        val treffer = eigeneTreffer + katalog
        return Suchergebnis(
            anfrage,
            if (protein) treffer.sortedByDescending { Tagebuch.proteinAnteil(it.lebensmittel.je100g) } else treffer,
            zuKurz = false,
            nachProtein = protein,
        )
    }

    /** Aus einem Eintrag, dessen Lebensmittel es nicht mehr gibt, wird die Nährwertangabe je 100 g zurückgerechnet. */
    private fun ausEintrag(eintrag: EssensEintrag): Lebensmittel {
        val faktor = if (eintrag.gramm > 0) 100.0 / eintrag.gramm else 0.0
        return Lebensmittel(name = eintrag.name, je100g = eintrag.naehrwerte * faktor)
    }

    /** Ein Doppeltipp auf „Speichern“ würde sonst zwei Einträge anlegen. */
    private val speicherSperre = DoppeltippSperre()

    /**
     * Trägt [menge] des Lebensmittels ins Tagebuch ein. Katalog-Lebensmittel werden dabei einmalig lokal gespeichert;
     * Portionsgröße und zuletzt benutzte Einheit merkt sich das Lebensmittel für das nächste Mal.
     */
    fun eintragen(
        lebensmittel: Lebensmittel,
        menge: Menge,
        mahlzeit: Mahlzeit,
        datum: LocalDate,
        favorit: Boolean,
        onFertig: () -> Unit,
    ) {
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            val gespeichert = tagebuchRepository.speichereLebensmittel(lebensmittel)
            // Die im Dialog gewählte Portion gilt, auch wenn das Lebensmittel schon mit einer anderen gespeichert war.
            val effektiv = gespeichert.copy(
                portionName = lebensmittel.portionName,
                portionGramm = lebensmittel.portionGramm,
                standardEinheit = menge.einheit,
            )
            tagebuchRepository.merkeEinheiten(effektiv.id, effektiv.portionName, effektiv.portionGramm, effektiv.standardEinheit)
            if (favorit != gespeichert.istFavorit) tagebuchRepository.setzeFavorit(gespeichert.id, favorit)
            Tagebuch.eintrag(effektiv, menge, mahlzeit, datum)?.let { tagebuchRepository.fuegeEintragHinzu(it) }
            onFertig()
        }
    }

    /**
     * Sucht einen gescannten Barcode, zuerst in den eigenen Lebensmitteln. [onUnbekannt] bekommt die Katalog-ID,
     * unter der ein neu angelegtes Lebensmittel beim nächsten Scan gefunden wird.
     */
    fun sucheBarcode(code: String, onGefunden: (LebensmittelZeile) -> Unit, onUnbekannt: (String?) -> Unit) {
        val schluessel = Barcode.schluessel(code) ?: return onUnbekannt(null)
        viewModelScope.launch {
            val gefunden = tagebuchRepository.observeLebensmittel().first().firstOrNull { Barcode.passt(it.katalogId, schluessel) }
                ?: suchdienst.index().erstes { Barcode.passt(it.id, schluessel) }?.alsLebensmittel()
            if (gefunden != null) {
                onGefunden(LebensmittelZeile(gefunden, Mengen.vorschlag(gefunden)))
            } else {
                onUnbekannt(Barcode.EIGEN + code.trim())
            }
        }
    }

    fun schnellKalorien(kcal: Double, protein: Double, kohlenhydrate: Double, fett: Double, mahlzeit: Mahlzeit, datum: LocalDate, onFertig: () -> Unit) {
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            tagebuchRepository.fuegeEintragHinzu(Tagebuch.schnellKalorien(kcal, mahlzeit, datum, protein, kohlenhydrate, fett))
            onFertig()
        }
    }

    /** Legt ein eigenes Lebensmittel an; danach wählt der Nutzer die Menge, wie bei jedem anderen. */
    fun eigenesAnlegen(
        name: String,
        je100g: Naehrwerte,
        portionName: String?,
        portionGramm: Double?,
        katalogId: String?,
        onAngelegt: (LebensmittelZeile) -> Unit,
    ) {
        if (!speicherSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            val gespeichert = tagebuchRepository.speichereLebensmittel(
                Lebensmittel(name = name.trim(), je100g = je100g, portionName = portionName, portionGramm = portionGramm, katalogId = katalogId),
            )
            onAngelegt(LebensmittelZeile(gespeichert, Mengen.vorschlag(gespeichert)))
        }
    }

    /** Lädt, wie viele Einträge ein eigenes Lebensmittel nutzen — für das Häkchen beim Korrigieren. */
    fun zumBearbeiten(lebensmittel: Lebensmittel, onBereit: (anzahlEintraege: Int) -> Unit) {
        viewModelScope.launch { onBereit(tagebuchRepository.anzahlEintraege(lebensmittel.id)) }
    }

    fun eigenesKorrigieren(vorher: Lebensmittel, eingabe: LebensmittelEingabe, onFertig: () -> Unit) {
        viewModelScope.launch {
            tagebuchRepository.aktualisiereLebensmittel(vorher.mitEingabe(eingabe), eingabe.eintraegeMitkorrigieren)
            onFertig()
        }
    }

    fun eigenesLoeschen(lebensmittel: Lebensmittel, onFertig: () -> Unit) {
        viewModelScope.launch {
            tagebuchRepository.loescheLebensmittel(lebensmittel.id)
            onFertig()
        }
    }

    private companion object {
        const val TIPP_PAUSE_MS = 150L
        const val MIN_ZEICHEN = 2
    }
}
