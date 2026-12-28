package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.model.UnlockedAchievement

fun UnlockedAchievementEntity.asExternalModel(): UnlockedAchievement = UnlockedAchievement(
    achievementId = achievementId,
    freigeschaltetAm = freigeschaltetAm,
)

fun UnlockedAchievement.asEntity(): UnlockedAchievementEntity = UnlockedAchievementEntity(
    achievementId = achievementId,
    freigeschaltetAm = freigeschaltetAm,
)
