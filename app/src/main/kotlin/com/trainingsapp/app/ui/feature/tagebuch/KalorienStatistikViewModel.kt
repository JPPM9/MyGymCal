package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.domain.nutrition.WochenrueckblickRechner
import com.trainingsapp.app.domain.nutrition.Wochenrueckblick
import com.trainingsapp.app.data.repository.ErnaehrungsZielQuelle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.TagesSumme
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.calories.AktivitaetsSumme
import com.trainingsapp.app.domain.calories.Verbrauch
import com.trainingsapp.app.domain.calories.VerbrauchsVergleich
import com.trainingsapp.app.domain.nutrition.KalorienStatistik
import com.trainingsapp.app.domain.nutrition.MakroVerteilung
import com.trainingsapp.app.domain.nutrition.WochenUebersicht
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.domain.statistics.WochenWert
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class KalorienStatistikUiState(
    val geladen: Boolean = false,
    val zeitraum: StatistikZeitraum = StatistikZeitraum.ZWOELF_WOCHEN,
    /** Es gibt mindestens einen Tagebuch-Eintrag. */
    val hatDaten: Boolean = false,
    val woche: WochenUebersicht? = null,
    val wochenDurchschnitt: List<WochenWert> = emptyList(),
    val tageswerte: List<WochenWert> = emptyList(),
    val durchschnittImZeitraum: Double? = null,
    val erfassteTageImZeitraum: Int = 0,
    val makros: MakroVerteilung? = null,
    /** Kalorien-Richtwert des gewählten Ziels aus dem Rechner (Wochendurchschnitt); null ohne Ziel. */
    val richtwertKcal: Int? = null,
    /** Rückblick auf die abgeschlossene Woche (sonntags auf die laufende); null ohne Einträge in der Woche. */
    val rueckblick: Wochenrueckblick? = null,
    /** Geschätzter Verbrauch der letzten 14 Tage (gleiche Tage wie [tageswerte]); leer ohne Profil mit Gewicht. */
    val verbrauchTage: List<WochenWert> = emptyList(),
    /** Eingetragene Aktivitäten der laufenden Woche. */
    val aktivitaetWoche: AktivitaetsSumme = AktivitaetsSumme(0, 0, 0),
    val verbrauchVergleich: VerbrauchsVergleich = VerbrauchsVergleich(0, null, 0, null),
)

/** Alles, was für die Verbrauchs-Auswertung gebraucht wird. */
private data class VerbrauchsEingabe(
    val profil: UserProfile?,
    val sessions: List<WorkoutSession>,
    val aktivitaeten: List<Aktivitaet>,
)

private const val TAGE = 14

@HiltViewModel
class KalorienStatistikViewModel @Inject constructor(
    tagebuchRepository: TagebuchRepository,
    zielQuelle: ErnaehrungsZielQuelle,
    userProfileRepository: UserProfileRepository,
    workoutSessionRepository: WorkoutSessionRepository,
    activityLogRepository: ActivityLogRepository,
) : ViewModel() {

    private val zeitraum = MutableStateFlow(StatistikZeitraum.ZWOELF_WOCHEN)
    private val heute = MutableStateFlow(LocalDate.now())

    private val verbrauchsEingabe = combine(
        userProfileRepository.observeProfile(),
        workoutSessionRepository.observeCompletedSessions(),
        activityLogRepository.observeAll(),
        ::VerbrauchsEingabe,
    )

    // Die Auswertung läuft im Hintergrund; das Composable bekommt nur fertige Zahlen.
    val uiState: StateFlow<KalorienStatistikUiState> = combine(
        tagebuchRepository.observeTagessummen(),
        combine(zeitraum, heute) { zr, tag -> zr to tag },
        combine(zielQuelle.tagesZiel, zielQuelle.koerpergewichtKg) { ziel, gewicht -> ziel to gewicht },
        verbrauchsEingabe,
    ) { summen, (zr, heute), (ziel, gewicht), verbrauch ->
        val richt = ziel?.kcal
        val (schnitt, tage) = KalorienStatistik.durchschnittImZeitraum(summen, zr, heute)
        KalorienStatistikUiState(
            geladen = true,
            zeitraum = zr,
            hatDaten = summen.any { it.eintraege > 0 },
            woche = KalorienStatistik.wochenUebersicht(summen, heute),
            wochenDurchschnitt = KalorienStatistik.wochenDurchschnitt(summen, zr, heute),
            tageswerte = KalorienStatistik.tageswerte(summen, heute, TAGE),
            durchschnittImZeitraum = schnitt,
            erfassteTageImZeitraum = tage,
            makros = KalorienStatistik.makroVerteilung(summen, zr, heute),
            richtwertKcal = richt,
            rueckblick = WochenrueckblickRechner.berechne(summen, heute, ziel, gewicht),
            verbrauchTage = Verbrauch.tageswerte(heute, TAGE, verbrauch.profil, verbrauch.sessions, verbrauch.aktivitaeten)
                .takeIf { tage -> tage.any { it.wert > 0 } }.orEmpty(),
            aktivitaetWoche = heute.with(DayOfWeek.MONDAY).let { montag ->
                Verbrauch.summe(verbrauch.aktivitaeten, montag, montag.plusDays(6), verbrauch.profil?.gewichtKg)
            },
            verbrauchVergleich = Verbrauch.vergleich(
                heute = heute,
                ab = ersterTag(summen, verbrauch),
                profil = verbrauch.profil,
                sessions = verbrauch.sessions,
                aktivitaeten = verbrauch.aktivitaeten,
            ),
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KalorienStatistikUiState())

    /** Der erste Tag mit irgendwelchen Daten — davor gibt es keine „freien Tage“, nur die Zeit vor der App. */
    private fun ersterTag(summen: List<TagesSumme>, verbrauch: VerbrauchsEingabe): LocalDate? {
        val zone = ZoneId.systemDefault()
        return (
            summen.filter { it.eintraege > 0 }.map { it.datum } +
                verbrauch.aktivitaeten.map { it.datum } +
                verbrauch.sessions.map { it.startZeit.atZone(zone).toLocalDate() }
            ).minOrNull()
    }

    /** Beim Zurückkehren in die App: nach Mitternacht die Wochen neu ab dem heutigen Tag rechnen. */
    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }

    fun onZeitraumChange(neu: StatistikZeitraum) {
        zeitraum.value = neu
    }
}
