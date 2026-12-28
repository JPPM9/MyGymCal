package com.trainingsapp.app.ui.feature.statistics

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.domain.insights.Insight
import com.trainingsapp.app.domain.insights.SatzVorschlag
import com.trainingsapp.app.domain.insights.MuskelStatus
import com.trainingsapp.app.domain.statistics.Monatsrueckblick
import com.trainingsapp.app.domain.progression.UebungsFortschritt
import com.trainingsapp.app.domain.records.ExercisePersonalRecord
import com.trainingsapp.app.domain.records.GlobaleRekorde
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.domain.statistics.StrukturBilanz
import com.trainingsapp.app.domain.statistics.TrainingsKalender
import com.trainingsapp.app.domain.statistics.WochenWert
import java.time.LocalDate

sealed interface StatistikUiState {
    data object Loading : StatistikUiState
    data class Success(
        val heute: LocalDate,
        val zeitraum: StatistikZeitraum,
        val haeufigkeit: List<WochenWert>,
        val volumen: List<WochenWert>,
        val trainingszeit: List<WochenWert>,
        val durchschnittsgewicht: List<WochenWert>,
        val muskelgruppenVerteilung: Map<MuscleGroup, Double>,
        val verfuegbareUebungen: List<Exercise>,
        val ausgewaehlteUebung: Exercise?,
        /** Vor 4 Wochen / letztes Training / Bestwert und Verlauf der gewählten Übung. */
        val fortschritt: UebungsFortschritt?,
        val uebungsRekorde: List<ExercisePersonalRecord>,
        val globaleRekorde: GlobaleRekorde,
        /** Immer die letzten 12 Wochen, unabhängig vom gewählten Zeitraum. */
        val trainingskalender: TrainingsKalender,
        /** Drücken/Ziehen/Beine der letzten 28 Tage, ebenfalls unabhängig vom Zeitraum-Filter. */
        val strukturBilanz: StrukturBilanz,
        val insights: List<Insight>,
        /** Zum Stagnations-Hinweis: was sich übernehmen lässt. */
        val satzVorschlag: SatzVorschlag? = null,
        /** Gerade übernommen und noch rückgängig zu machen. */
        val uebernommen: SatzVorschlag? = null,
        /** Letzter Tag der laufenden leichteren Woche, sonst null. */
        val leichteWocheBis: LocalDate? = null,
        val leichteWocheAngebot: Boolean = false,
        val muskelErholung: List<MuskelStatus>,
        /** Alle nicht archivierten Übungen, für die Liste hinter der Körperkarte. */
        val uebungen: List<Exercise>,
        /** Alle Monate mit Training, der neueste zuerst. */
        val monate: List<Monatsrueckblick>,
    ) : StatistikUiState
}
