package com.trainingsapp.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.trainingsapp.app.MainActivity
import com.trainingsapp.app.R
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.repository.ActivityLogRepository
import com.trainingsapp.app.data.repository.TagebuchRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.di.ApplicationScope
import com.trainingsapp.app.domain.calories.CalorieCalculator
import com.trainingsapp.app.domain.calories.Trainingstage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Startbildschirm-Widget „Heute“: Training und übrige Kalorien. Neu gezeichnet alle 30 Minuten (auch über Mitternacht
 * und nach einem Neustart) und immer, wenn die App verlassen wird.
 */
@AndroidEntryPoint
class HeuteWidget : AppWidgetProvider() {

    @Inject lateinit var plaene: TrainingPlanRepository
    @Inject lateinit var einheiten: WorkoutSessionRepository
    @Inject lateinit var profile: UserProfileRepository
    @Inject lateinit var tagebuch: TagebuchRepository
    @Inject lateinit var aktivitaeten: ActivityLogRepository
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val fertig = goAsync()
        scope.launch {
            try {
                val inhalt = lade()
                manager.updateAppWidget(ids, ansicht(context, inhalt))
            } finally {
                fertig.finish()
            }
        }
    }

    private suspend fun lade(): WidgetInhalt {
        val heute = LocalDate.now()
        val aktivePlaene = plaene.observeActivePlans().first()
        val sessions = einheiten.getCompletedSessions()
        val profil = profile.observeProfile().first()
        // Dasselbe Tagesziel wie im Ernährungstagebuch, mit Trainings- und Ruhetag.
        val kontext = Trainingstage.kontext(
            profil?.training ?: TrainingProfile(), aktivePlaene, sessions,
            heute = heute, aktivitaetstage = aktivitaeten.observeAll().first().map { it.datum }.toSet(),
        )
        val ziel = profil?.let { p ->
            CalorieCalculator.calculate(p, profile.observeActivities().first(), kontext.trainingstageProWoche)
                ?.ziele?.firstOrNull { it.ziel == p.aktivesZiel }?.kalorienFuer(kontext.heuteIstTrainingstag)
        }
        val gegessen = tagebuch.observeEintraege(heute).first().sumOf { it.naehrwerte.kcal }.roundToInt()
        return widgetInhalt(heute, aktivePlaene, sessions, ziel, gegessen)
    }

    private fun ansicht(context: Context, inhalt: WidgetInhalt) = RemoteViews(context.packageName, R.layout.widget_heute).apply {
        setTextViewText(R.id.widget_titel, inhalt.titel)
        setTextViewText(R.id.widget_training, inhalt.training)
        setTextViewText(R.id.widget_kalorien, inhalt.kalorien)
        setOnClickPendingIntent(
            R.id.widget_flaeche,
            PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
        )
    }

    companion object {
        /** Alle aufgestellten Widgets neu zeichnen; ohne Widget passiert nichts. */
        fun aktualisiere(context: Context) {
            val ids = AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, HeuteWidget::class.java))
            if (ids == null || ids.isEmpty()) return
            context.sendBroadcast(
                Intent(context, HeuteWidget::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            )
        }
    }
}
