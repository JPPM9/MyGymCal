package com.trainingsapp.app.ui.feature.history.list

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.WorkoutSession
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Kalender-Zeiträume statt rollierender Tage: „Diese Woche“ heißt ab Montag. */
enum class HistoryZeitraum(val anzeigename: String) {
    ALLE(tr("Alle", "All")),
    WOCHE(tr("Diese Woche", "This week")),
    MONAT(tr("Dieser Monat", "This month")),
    JAHR(tr("Dieses Jahr", "This year")),
}

data class HistoryFilter(
    val zeitraum: HistoryZeitraum = HistoryZeitraum.ALLE,
    val exerciseId: Long? = null,
    val suche: String = "",
)

/** Übung, die in mindestens einem abgeschlossenen Training vorkommt (auch archivierte). */
data class HistoryExerciseOption(val id: Long, val name: String)

/** Eine Zeile der Monatsliste: ein Training oder eine eingetragene Aktivität. */
sealed interface HistoryEintrag {
    val datum: LocalDate
}

data class HistorySessionSummary(
    val session: WorkoutSession,
    val volume: Double,
    val exerciseNames: List<String>,
    val setCount: Int,
    /** Anzahl der Übungen, in denen in dieser Einheit ein Rekord aufgestellt wurde. */
    val rekorde: Int,
) : HistoryEintrag {
    override val datum: LocalDate get() = session.startZeit.atZone(ZoneId.systemDefault()).toLocalDate()
}

/** Eine Aktivität mit ihren kcal (eigene Angabe oder Schätzung; null ohne Gewicht). */
data class HistoryAktivitaet(val aktivitaet: Aktivitaet, val kcal: Int?) : HistoryEintrag {
    override val datum: LocalDate get() = aktivitaet.datum
}

data class HistoryMonth(
    val monat: YearMonth,
    val sessions: List<HistorySessionSummary>,
    val aktivitaeten: List<HistoryAktivitaet> = emptyList(),
) {
    val volumen: Double get() = sessions.sumOf { it.volume }

    /** Trainings und Aktivitäten gemeinsam, neueste zuerst. */
    val eintraege: List<HistoryEintrag> get() = (sessions + aktivitaeten).sortedByDescending { it.datum }
}

sealed interface HistoryListUiState {
    data object Loading : HistoryListUiState
    data class Success(
        val months: List<HistoryMonth>,
        val filter: HistoryFilter,
        val availableExercises: List<HistoryExerciseOption>,
        /** Unterscheidet „noch nie trainiert“ (weder Training noch Aktivität) von „Filter findet nichts“. */
        val hatTrainings: Boolean,
        /** Nicht leer = Auswahlmodus aktiv (per langem Druck auf ein Training gestartet). */
        val selectedIds: Set<Long> = emptySet(),
    ) : HistoryListUiState {
        val selectionMode: Boolean get() = selectedIds.isNotEmpty()
        val sessions: List<HistorySessionSummary> get() = months.flatMap { it.sessions }
    }
}
