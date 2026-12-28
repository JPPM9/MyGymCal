package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** achievementId entspricht der ID aus AchievementDefinitions — kein FK, da die
 * Katalogliste selbst nicht in der DB liegt, sondern fest im Code hinterlegt ist. */
@Entity(tableName = "unlocked_achievements")
data class UnlockedAchievementEntity(
    @PrimaryKey val achievementId: String,
    val freigeschaltetAm: Instant = Instant.now(),
)
