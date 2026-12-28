package com.trainingsapp.app.ui.feature.dashboard

import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.Weekday
import java.time.LocalDate

data class DayStatus(
    val date: LocalDate,
    val weekday: Weekday,
    val hasPlannedTraining: Boolean,
    val hasCompletedSession: Boolean,
)

data class DashboardUiState(
    val heute: LocalDate = LocalDate.now(),
    val todaysPlans: List<TrainingPlan> = emptyList(),
    /** Nächster Plan der Rotation (A → B → C), falls Pläne in der Rotation stehen. */
    val rotationNext: TrainingPlan? = null,
    /** Begonnenes, nie beendetes Training — Block „Training läuft noch“. */
    val openSession: OffeneSession? = null,
    /** Seit Stunden kein Satz mehr: Speichern statt Fortsetzen anbieten. */
    val openSessionForgotten: Boolean = false,
    val serieWochen: Int = 0,
    val weekOverview: List<DayStatus> = emptyList(),
    /** Einheiten dieser Woche und das Ziel dazu, gezählt wie in der Statistik; Ziel null = keins gesetzt. */
    val einheitenDieseWoche: Int = 0,
    val wochenziel: Int? = null,
    /** Sonntag und Montag: Link „Wochenrückblick ansehen“ in „Deine Woche“. */
    val zeigeWochenrueckblick: Boolean = false,
    val isLoading: Boolean = true,
)

/** Die angelegten Orte und der gerade gewählte — für den Ortswechsel auf der Startseite. */
data class OrtAuswahl(
    val orte: List<Location> = emptyList(),
    val aktuellerId: Long? = null,
) {
    val aktuell: Location? get() = orte.firstOrNull { it.id == aktuellerId }
}
