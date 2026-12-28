package com.trainingsapp.app.data.model

import java.time.Instant

data class UnlockedAchievement(
    val achievementId: String,
    val freigeschaltetAm: Instant = Instant.now(),
)
