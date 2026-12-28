package com.trainingsapp.app

import android.app.Application
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.data.local.ExerciseSeeder
import com.trainingsapp.app.data.repository.WochenregelMerker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TrainingsApp : Application() {

    @Inject lateinit var exerciseSeeder: ExerciseSeeder
    @Inject lateinit var wochenregelMerker: WochenregelMerker

    override fun onCreate() {
        Sprache.lade(this)
        super.onCreate()
        exerciseSeeder.seedIfEmpty()
        wochenregelMerker.starte()
    }
}
