package com.trainingsapp.app.ui.widget

import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.domain.plans.RotationsPlaner
import java.time.LocalDate
import java.time.ZoneId

/** Was auf dem Startbildschirm steht. */
data class WidgetInhalt(val titel: String, val training: String, val kalorien: String)

fun widgetInhalt(
    heute: LocalDate,
    plaene: List<TrainingPlan>,
    sessions: List<WorkoutSession>,
    kalorienZiel: Int?,
    gegessen: Int,
    zone: ZoneId = ZoneId.systemDefault(),
): WidgetInhalt {
    val trainiert = sessions.any { it.startZeit.atZone(zone).toLocalDate() == heute }
    val wochentag = heute.toWeekday()
    val heutige = plaene.filter { wochentag in it.wochentage }
    val naechster = RotationsPlaner.naechster(plaene, sessions)
    val training = when {
        trainiert -> tr("Heute trainiert ✓", "Trained today ✓")
        heutige.isNotEmpty() -> heutige.joinToString(" · ") { planText(it.name) }
        naechster != null -> tr("Als Nächstes: ${planText(naechster.name)}", "Up next: ${planText(naechster.name)}")
        else -> tr("Trainingsfrei", "Rest day")
    }
    val kalorien = when {
        kalorienZiel == null -> tr("Kein Kalorienziel gewählt", "No calorie target chosen")
        gegessen <= kalorienZiel -> tr("Noch ${(kalorienZiel - gegessen).formatTausend()} kcal", "${(kalorienZiel - gegessen).formatTausend()} kcal left")
        else -> tr("${(gegessen - kalorienZiel).formatTausend()} kcal über dem Ziel", "${(gegessen - kalorienZiel).formatTausend()} kcal over target")
    }
    // Das Datum zeigt, ob der Stand von heute ist.
    return WidgetInhalt(tr("Heute · ${wochentag.anzeigename} ${heute.dayOfMonth}.${heute.monthValue}.", "Today · ${wochentag.anzeigename} ${heute.dayOfMonth}/${heute.monthValue}"), training, kalorien)
}
