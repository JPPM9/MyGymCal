package com.trainingsapp.app.core.notification

import com.trainingsapp.app.core.common.tr
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.trainingsapp.app.MainActivity
import com.trainingsapp.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Laufende Trainings-Benachrichtigung. Dauer und Pausen-Countdown rendert das System selbst
 * über einen Chronometer — aktualisiert wird nur bei Zustandswechseln, nicht sekündlich.
 * Bewusst kein Foreground-Service: die Session liegt ohnehin sicher in Room.
 */
@Singleton
class SessionNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    @Volatile
    private var gemeldetePauseEndeMillis: Long? = null

    init {
        val systemManager = context.getSystemService(NotificationManager::class.java)
        systemManager.createNotificationChannel(
            NotificationChannel(CHANNEL_TRAINING, tr("Laufendes Training", "Workout in progress"), NotificationManager.IMPORTANCE_LOW)
                .apply { description = tr("Zeigt Dauer und Pause während eines Trainings", "Shows duration and rest during a workout") },
        )
        systemManager.createNotificationChannel(
            NotificationChannel(CHANNEL_PAUSE, tr("Pause vorbei", "Rest is over"), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = tr("Meldet das Ende der Pausenzeit", "Tells you when the rest is over") },
        )
    }

    fun zeigeTraining(titel: String, startZeit: Instant) {
        post(
            ID_TRAINING,
            basis(CHANNEL_TRAINING)
                .setContentTitle(titel)
                .setContentText(tr("Training läuft", "Workout in progress"))
                .setWhen(startZeit.toEpochMilli())
                .setUsesChronometer(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build(),
        )
    }

    fun zeigePause(titel: String, exerciseName: String, ende: Instant) {
        if (gemeldetePauseEndeMillis != ende.toEpochMilli()) gemeldetePauseEndeMillis = null
        post(
            ID_TRAINING,
            basis(CHANNEL_TRAINING)
                .setContentTitle(titel)
                .setContentText(tr("Pause · $exerciseName", "Rest · $exerciseName"))
                .setWhen(ende.toEpochMilli())
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build(),
        )
    }

    fun pauseVorbei(exerciseName: String, endeMillis: Long? = null) {
        if (endeMillis != null && gemeldetePauseEndeMillis == endeMillis) return
        gemeldetePauseEndeMillis = endeMillis
        post(
            ID_PAUSE,
            basis(CHANNEL_PAUSE)
                .setContentTitle(tr("Pause vorbei", "Rest is over"))
                .setContentText(tr("Weiter geht's: $exerciseName", "Next: $exerciseName"))
                .setAutoCancel(true)
                .setTimeoutAfter(PAUSE_HINWEIS_MILLIS)
                .build(),
        )
    }

    fun beende() {
        gemeldetePauseEndeMillis = null
        manager.cancel(ID_TRAINING)
        manager.cancel(ID_PAUSE)
    }

    private fun basis(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_training)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setContentIntent(oeffneApp())

    private fun oeffneApp(): PendingIntent {
        // Wie ein Tipp aufs App-Icon: holt die bestehende Aufgabe nach vorn, statt den
        // Navigationsstand neu aufzubauen.
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun post(id: Int, notification: android.app.Notification) {
        if (!darfBenachrichtigen()) return
        // Die Berechtigung kann zwischen Prüfung und Aufruf entzogen werden — dann still
        // ohne Benachrichtigung weiter, statt abzustürzen.
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun darfBenachrichtigen(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private companion object {
        const val CHANNEL_TRAINING = "training"
        const val CHANNEL_PAUSE = "pause"
        const val ID_TRAINING = 1
        const val ID_PAUSE = 2
        const val PAUSE_HINWEIS_MILLIS = 60_000L
    }
}
