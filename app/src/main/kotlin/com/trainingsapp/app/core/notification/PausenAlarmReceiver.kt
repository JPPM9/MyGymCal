package com.trainingsapp.app.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.dataStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Empfängt den Pausen-Alarm des [AlarmManager] auch bei gesperrtem Gerät. */
@AndroidEntryPoint
class PausenAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var sessionNotifier: SessionNotifier

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PausenAlarmPlaner.ACTION_PAUSE_VORBEI) return
        val uebung = intent.getStringExtra(PausenAlarmPlaner.EXTRA_UEBUNG) ?: return
        val endeMillis = intent.getLongExtra(PausenAlarmPlaner.EXTRA_ENDE_MILLIS, -1L)
        // Seit der Alarm den Trainingsbildschirm überlebt, kann er überholt sein. Kurzes Lesen, daher ohne goAsync.
        if (!SettingsKeys.alarmNochAktuell(runBlocking { context.dataStore.data.first() }, endeMillis)) return
        sessionNotifier.pauseVorbei(uebung, endeMillis)
    }
}
