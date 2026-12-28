package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.domain.insights.Wochenziel
import java.time.LocalDate

/**
 * Die Regel der Woche ab [montag]: ihre eigene, sonst die zuletzt davor gespeicherte — ohne die App zu öffnen, konnte
 * sich nichts ändern. Vor der ersten gespeicherten Woche gelten die Standardregeln.
 */
fun Map<LocalDate, Wochenregel>.gueltigIn(montag: LocalDate): Wochenregel =
    keys.filter { it <= montag }.maxOrNull()?.let(::getValue) ?: Wochenregel()

/**
 * Was in einer Woche für Tagesziel und Herausforderungen galt, aus Plänen und Profil. Gespeichert wird die Regel, nicht
 * die Punktzahl: so bleiben vergangene XP stabil, und gelöschte Trainings nehmen ihre Punkte trotzdem mit.
 * Die leere Regel sind die Standardregeln (Wochen ohne gespeicherten Stand).
 */
data class Wochenregel(
    val wochenziel: Int? = null,
    val ziel: TrainingsZiel? = null,
    val einheitTage: Set<Weekday> = emptySet(),
    val aktivitaetTage: Set<Weekday> = emptySet(),
) {
    fun art(tag: LocalDate): TageszielArt = when (tag.toWeekday()) {
        in aktivitaetTage -> TageszielArt.AKTIVITAET
        in einheitTage -> TageszielArt.EINHEIT
        else -> TageszielArt.RUHETAG
    }

    companion object {
        fun aus(plaene: List<TrainingPlan>, profil: TrainingProfile?): Wochenregel {
            val feste = plaene.flatMap { it.wochentage }.toSet()
            return Wochenregel(
                wochenziel = Wochenziel.aus(profil, plaene)?.einheiten,
                ziel = profil?.ziel,
                einheitTage = feste.ifEmpty { profil?.bevorzugteTage.orEmpty() },
                aktivitaetTage = if (profil?.ziel == TrainingsZiel.FUSSBALL_ATHLETIK) profil.fussballTage else emptySet(),
            )
        }
    }
}
