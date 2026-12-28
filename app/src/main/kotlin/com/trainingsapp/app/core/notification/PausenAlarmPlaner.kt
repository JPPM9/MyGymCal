package com.trainingsapp.app.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plant den „Pause vorbei“-Hinweis über den System-[AlarmManager] (`setAndAllowWhileIdle`,
 * ohne zusätzliche Sonderberechtigung), damit der Alarm auch bei gesperrtem Bildschirm
 * im Doze-Modus zuverlässig auslöst.
 */
@Singleton
class PausenAlarmPlaner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun plane(exerciseName: String, ende: Instant) {
        val manager = alarmManager ?: return
        val triggerAtMillis = maxOf(ende.toEpochMilli(), System.currentTimeMillis())
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent(exerciseName, ende.toEpochMilli()),
        )
    }

    fun abbrechen() {
        alarmManager?.cancel(pendingIntent("", 0L))
    }

    private fun pendingIntent(exerciseName: String, endeMillis: Long): PendingIntent {
        val intent = Intent(context, PausenAlarmReceiver::class.java).apply {
            action = ACTION_PAUSE_VORBEI
            putExtra(EXTRA_UEBUNG, exerciseName)
            putExtra(EXTRA_ENDE_MILLIS, endeMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_PAUSE_VORBEI = "com.trainingsapp.app.ACTION_PAUSE_VORBEI"
        const val EXTRA_UEBUNG = "uebung"
        const val EXTRA_ENDE_MILLIS = "endeMillis"
        private const val REQUEST_CODE = 1002
    }
}
