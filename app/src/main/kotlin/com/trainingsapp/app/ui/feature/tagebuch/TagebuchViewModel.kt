package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.domain.session.DoppeltippSperre
import android.os.SystemClock
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.katalog.LebensmittelSuchdienst
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WaterRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.calories.CalorieCalculator
import com.trainingsapp.app.domain.calories.Trainingstage
import com.trainingsapp.app.domain.calories.Verbrauch
import com.trainingsapp.app.domain.nutrition.EintragKorrektur
import com.trainingsapp.app.domain.nutrition.Tagebuch
import com.trainingsapp.app.domain.nutrition.TagesZiel
import com.trainingsapp.app.domain.nutrition.Tagesbilanz
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

/** Was zuletzt mit einem Eintrag passiert ist — Grundlage der „Rückgängig“-Leiste. */
data class EintragAktion(
    val nummer: Long,
    val art: Art,
    val eintrag: EssensEintrag,
    /** Bei mehreren kopierten Einträgen bzw. beim Gericht: die IDs, die „Rückgängig“ entfernt. */
    val ids: List<Long> = emptyList(),
) {
    enum class Art { GELOESCHT, DUPLIZIERT, KOPIERT, GERICHT }

    val text: String
        get() = when (art) {
            Art.GELOESCHT -> tr("„${standardText(eintrag.name)}“ gelöscht", "Deleted “${standardText(eintrag.name)}”")
            Art.DUPLIZIERT -> tr("„${standardText(eintrag.name)}“ dupliziert", "Duplicated “${standardText(eintrag.name)}”")
            Art.KOPIERT -> tr("Vom Vortag übernommen (${ids.size})", "Copied from the day before (${ids.size})")
            Art.GERICHT -> tr("„${eintrag.name}“ als Gericht gespeichert", "Saved “${eintrag.name}” as a dish")
        }
}

/** Eine eingetragene Aktivität mit ihren kcal (eigene Angabe oder Schätzung; null ohne Gewicht). */
data class AktivitaetZeile(val aktivitaet: Aktivitaet, val kcal: Int?)

/** Verbrauch des Tages: eingetragene Aktivitäten, das Krafttraining aus den Einheiten und die Summe. */
data class VerbrauchsStand(
    val aktivitaeten: List<AktivitaetZeile> = emptyList(),
    val kraftMinuten: Int = 0,
    val kraftKcal: Int = 0,
    /** Schätzung für den ganzen Tag; null ohne Profil mit Alter, Größe und Gewicht. */
    val verbrauchKcal: Int? = null,
)

/** Wasser des gewählten Tages gegen den Richtwert (aus Körpergewicht und Sport, sonst 2,5 l). */
data class WasserAnzeige(
    val ml: Int = 0,
    val zielMl: Int = STANDARD_ZIEL_ML,
) {
    companion object {
        const val STANDARD_ZIEL_ML = 2500
    }
}

data class TagebuchUiState(
    val datum: LocalDate = LocalDate.now(),
    val bilanz: Tagesbilanz = Tagebuch.bilanz(emptyList(), null),
    val wasser: WasserAnzeige = WasserAnzeige(),
    val eintraege: Map<Mahlzeit, List<EssensEintrag>> = emptyMap(),
    /** Heute-Hinweis, falls das Ziel für einen Trainings- bzw. Ruhetag gilt; null sonst. */
    val zielHinweis: String? = null,
    val verbrauch: VerbrauchsStand = VerbrauchsStand(),
    val aktion: EintragAktion? = null,
    /** Der Eintrag, der gerade korrigiert wird. */
    val bearbeitung: EintragBearbeitung? = null,
    /** Die Einträge des Vortags, für „Wie am Vortag“. */
    val vortag: Map<Mahlzeit, List<EssensEintrag>> = emptyMap(),
    /** Ab so viel Gramm Protein zählt eine Mahlzeit als proteinreich; null ohne Körpergewicht. */
    val proteinSchwelle: Int? = null,
) {
    val istHeute: Boolean get() = datum == LocalDate.now()
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class TagebuchViewModel @Inject constructor(
    private val tagebuchRepository: TagebuchRepository,
    private val waterRepository: WaterRepository,
    suchdienst: LebensmittelSuchdienst,
    userProfileRepository: UserProfileRepository,
    trainingPlanRepository: TrainingPlanRepository,
    workoutSessionRepository: WorkoutSessionRepository,
    activityLogRepository: ActivityLogRepository,
) : ViewModel() {

    init {
        // Katalog und Suchindex im Hintergrund vorbereiten, damit das Auswahlfenster sofort bereit ist.
        viewModelScope.launch { suchdienst.index() }
    }

    private val datum = MutableStateFlow(LocalDate.now())
    private var zuletztHeute = LocalDate.now()
    private val aktion = MutableStateFlow<EintragAktion?>(null)
    private val bearbeitung = MutableStateFlow<EintragBearbeitung?>(null)
    private var aktionsZaehler = 0L

    /** Tagesziel aus dem Kalorienrechner: das gewählte Ziel, für heute mit Trainings-/Ruhetag-Aufteilung, plus Wasser-Richtwert. */
    private data class ZielStand(val ziel: TagesZiel?, val hinweis: String?, val wasserZielMl: Int, val proteinSchwelle: Int?)

    private val zielHeute = combine(
        userProfileRepository.observeProfile(),
        userProfileRepository.observeActivities(),
        trainingPlanRepository.observeActivePlans(),
        combine(workoutSessionRepository.observeCompletedSessions(), activityLogRepository.observeAll()) { s, a -> s to a },
        datum,
    ) { profile, aktivitaeten, plaene, (sessions, geloggt), tag ->
        val heute = LocalDate.now()
        val kontext = Trainingstage.kontext(
            profile?.training ?: TrainingProfile(),
            plaene,
            sessions,
            heute = heute,
            aktivitaetstage = geloggt.map { it.datum }.toSet(),
        )
        val ergebnis = profile?.let { CalorieCalculator.calculate(it, aktivitaeten, kontext.trainingstageProWoche) }
        val wasserZiel = ergebnis?.wasserbedarfLiter?.let { (it * 1000).roundToInt() } ?: WasserAnzeige.STANDARD_ZIEL_ML
        val empfehlung = ergebnis?.ziele?.firstOrNull { it.ziel == profile.aktivesZiel }
        val schwelle = profile?.gewichtKg?.let { Tagebuch.proteinSchwelle(it) }
        if (empfehlung == null) {
            ZielStand(null, null, wasserZiel, schwelle)
        } else {
            // Trainings-/Ruhetag kennen wir nur für heute — für andere Tage gilt der Wochendurchschnitt.
            val trainingstag = kontext.heuteIstTrainingstag.takeIf { tag == heute }
            val aufteilung = empfehlung.tagesaufteilung
            val carbs = when {
                aufteilung == null || trainingstag == null -> empfehlung.kohlenhydrateGramm
                trainingstag -> aufteilung.trainingstagKohlenhydrate
                else -> aufteilung.ruhetagKohlenhydrate
            }
            ZielStand(
                TagesZiel(empfehlung.kalorienFuer(trainingstag), empfehlung.proteinGramm, empfehlung.fettGramm, carbs),
                when {
                    aufteilung == null || trainingstag == null -> null
                    trainingstag -> tr("Richtwert für einen Trainingstag", "Target for a training day")
                    else -> tr("Richtwert für einen Ruhetag", "Target for a rest day")
                },
                wasserZiel,
                schwelle,
            )
        }
    }

    private val verbrauch = combine(
        datum,
        userProfileRepository.observeProfile(),
        workoutSessionRepository.observeCompletedSessions(),
        datum.flatMapLatest { activityLogRepository.observeForDay(it) },
    ) { tag, profile, sessions, aktivitaeten ->
        val gewicht = profile?.gewichtKg
        val zone = ZoneId.systemDefault()
        val kraft = sessions.filter { it.startZeit.atZone(zone).toLocalDate() == tag }
        VerbrauchsStand(
            aktivitaeten = aktivitaeten.map { AktivitaetZeile(it, Verbrauch.kcalAktivitaet(it, gewicht)) },
            kraftMinuten = kraft.sumOf { (it.dauerSekunden ?: 0) / 60 },
            kraftKcal = gewicht?.let { g -> kraft.sumOf { Verbrauch.kcalKrafttraining(it, g) ?: 0 } } ?: 0,
            verbrauchKcal = Verbrauch.tagesverbrauch(tag, profile, sessions, aktivitaeten),
        )
    }

    val uiState: StateFlow<TagebuchUiState> = combine(
        datum,
        combine(
            datum.flatMapLatest { tagebuchRepository.observeEintraege(it) },
            datum.flatMapLatest { waterRepository.observeMilliliter(it) },
            datum.flatMapLatest { tagebuchRepository.observeEintraege(it.minusDays(1)) },
        ) { eintraege, ml, vortag -> Triple(eintraege, ml, vortag) },
        combine(zielHeute, verbrauch) { ziel, stand -> ziel to stand },
        aktion,
        bearbeitung,
    ) { tag, (eintraege, wasserMl, vortag), (ziel, stand), letzteAktion, inBearbeitung ->
        TagebuchUiState(
            datum = tag,
            bilanz = Tagebuch.bilanz(eintraege, ziel.ziel),
            wasser = WasserAnzeige(ml = wasserMl, zielMl = ziel.wasserZielMl),
            eintraege = Mahlzeit.entries.associateWith { m -> eintraege.filter { it.mahlzeit == m } },
            zielHinweis = ziel.hinweis,
            verbrauch = stand,
            aktion = letzteAktion,
            bearbeitung = inBearbeitung,
            vortag = vortag.groupBy { it.mahlzeit },
            proteinSchwelle = ziel.proteinSchwelle,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TagebuchUiState())

    /** +250/+500 ml bzw. −250 ml als „Rückgängig“ am gewählten Tag; die Menge sinkt nie unter 0. */
    fun trinke(deltaMl: Int) {
        viewModelScope.launch { waterRepository.addMilliliter(datum.value, deltaMl) }
    }

    fun verschiebeTag(tage: Long) {
        datum.update { it.plusDays(tage) }
        aktion.value = null
    }

    fun zuHeute() {
        datum.value = LocalDate.now()
        aktion.value = null
    }

    /** Beim Zurückkehren in die App: nach Mitternacht von „gestern“ auf den neuen Tag wechseln. */
    fun aktualisiereDatum() {
        val heute = LocalDate.now()
        datum.update { Tagebuch.datumNachPause(it, zuletztHeute, heute) }
        zuletztHeute = heute
    }

    fun loeschen(eintrag: EssensEintrag) {
        viewModelScope.launch {
            tagebuchRepository.loescheEintrag(eintrag.id)
            aktion.value = EintragAktion(++aktionsZaehler, EintragAktion.Art.GELOESCHT, eintrag)
        }
    }

    fun duplizieren(eintrag: EssensEintrag) {
        viewModelScope.launch {
            val neu = eintrag.copy(id = 0, erstelltAm = java.time.Instant.now())
            val id = tagebuchRepository.fuegeEintragHinzu(neu)
            aktion.value = EintragAktion(++aktionsZaehler, EintragAktion.Art.DUPLIZIERT, neu.copy(id = id))
        }
    }

    private val kopierSperre = DoppeltippSperre()

    /** Übernimmt eine Mahlzeit vom Vortag des angezeigten Tages. */
    fun wieAmVortag(mahlzeit: Mahlzeit) {
        val tag = datum.value
        // Direkt nach einem Tageswechsel kann der angezeigte Vortag noch zum alten Tag gehören.
        val vorlage = uiState.value.vortag[mahlzeit].orEmpty().filter { it.datum == tag.minusDays(1) }
        if (vorlage.isEmpty() || !kopierSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            val neu = Tagebuch.kopie(vorlage, tag)
            val ids = neu.map { tagebuchRepository.fuegeEintragHinzu(it) }
            aktion.value = EintragAktion(++aktionsZaehler, EintragAktion.Art.KOPIERT, neu.first(), ids)
        }
    }

    /** Speichert eine Mahlzeit als eigenes Lebensmittel; es steht danach unter den Favoriten. */
    fun alsGericht(name: String, eintraege: List<EssensEintrag>) {
        val gericht = Tagebuch.alsGericht(name, eintraege) ?: return
        if (!kopierSperre.erlaubt(SystemClock.elapsedRealtime())) return
        viewModelScope.launch {
            val id = tagebuchRepository.speichereLebensmittel(gericht).id
            aktion.value = EintragAktion(++aktionsZaehler, EintragAktion.Art.GERICHT, eintraege.first().copy(name = gericht.name), listOf(id))
        }
    }

    fun rueckgaengig() {
        val letzte = aktion.value ?: return
        viewModelScope.launch {
            when (letzte.art) {
                EintragAktion.Art.GELOESCHT -> tagebuchRepository.stelleEintragWiederHer(letzte.eintrag)
                EintragAktion.Art.DUPLIZIERT -> tagebuchRepository.loescheEintrag(letzte.eintrag.id)
                EintragAktion.Art.KOPIERT -> letzte.ids.forEach { tagebuchRepository.loescheEintrag(it) }
                EintragAktion.Art.GERICHT -> letzte.ids.forEach { tagebuchRepository.loescheLebensmittel(it) }
            }
            aktion.value = null
        }
    }

    /** Öffnet die Korrektur eines Eintrags; lädt dazu das Lebensmittel (Portion, eigene Werte) und wie oft es vorkommt. */
    fun bearbeite(eintrag: EssensEintrag) {
        viewModelScope.launch {
            val lebensmittel = eintrag.lebensmittelId?.let { tagebuchRepository.lebensmittel(it) }
            val eigenes = lebensmittel?.takeIf { it.quelle == LebensmittelQuelle.EIGEN }
            bearbeitung.value = EintragBearbeitung(
                eintrag = eintrag,
                basis = EintragKorrektur.rechenbasis(eintrag, lebensmittel),
                eigenesLebensmittel = eigenes,
                anzahlEintraege = eigenes?.let { tagebuchRepository.anzahlEintraege(it.id) } ?: 0,
            )
        }
    }

    fun bearbeitungBeenden() {
        bearbeitung.value = null
    }

    fun speichereKorrektur(neu: EssensEintrag) {
        viewModelScope.launch {
            tagebuchRepository.aktualisiereEintrag(neu)
            bearbeitung.value = null
        }
    }

    /** Löschen aus dem Korrektur-Dialog — mit derselben Rückgängig-Leiste wie beim Wischen. */
    fun loescheInBearbeitung() {
        val eintrag = bearbeitung.value?.eintrag ?: return
        bearbeitung.value = null
        loeschen(eintrag)
    }

    fun korrigiereLebensmittel(vorher: Lebensmittel, eingabe: LebensmittelEingabe) {
        viewModelScope.launch {
            tagebuchRepository.aktualisiereLebensmittel(vorher.mitEingabe(eingabe), eingabe.eintraegeMitkorrigieren)
            bearbeitung.value = null
        }
    }

    fun aktionAngezeigt() {
        aktion.value = null
    }
}
