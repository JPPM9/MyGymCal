package com.trainingsapp.app.core.common

import com.trainingsapp.app.data.model.Weekday
import java.time.DayOfWeek
import java.time.LocalDate

fun LocalDate.toWeekday(): Weekday = when (dayOfWeek) {
    DayOfWeek.MONDAY -> Weekday.MONTAG
    DayOfWeek.TUESDAY -> Weekday.DIENSTAG
    DayOfWeek.WEDNESDAY -> Weekday.MITTWOCH
    DayOfWeek.THURSDAY -> Weekday.DONNERSTAG
    DayOfWeek.FRIDAY -> Weekday.FREITAG
    DayOfWeek.SATURDAY -> Weekday.SAMSTAG
    DayOfWeek.SUNDAY -> Weekday.SONNTAG
}
