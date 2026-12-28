package com.trainingsapp.app.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern(tr("dd.MM.yyyy", "dd/MM/yyyy"), Sprache.locale).withZone(ZoneId.systemDefault())
private val dateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern(tr("dd.MM.yyyy, HH:mm", "dd/MM/yyyy, HH:mm"), Sprache.locale).withZone(ZoneId.systemDefault())
private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Sprache.locale).withZone(ZoneId.systemDefault())
private val localDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(tr("dd.MM.yyyy", "dd/MM/yyyy"), Sprache.locale)
private val localDateShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(tr("dd.MM.", "d MMM"), Sprache.locale)

fun Instant.toGermanDate(): String = dateFormatter.format(this)
fun Instant.toGermanDateTime(): String = dateTimeFormatter.format(this)
fun Instant.toGermanTime(): String = timeFormatter.format(this)
fun LocalDate.toGermanDate(): String = localDateFormatter.format(this)
fun LocalDate.toGermanDateShort(): String = localDateShortFormatter.format(this)
fun Instant.toGermanDateShort(): String = atZone(ZoneId.systemDefault()).toLocalDate().toGermanDateShort()

fun formatDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours > 0) tr("$hours Std. $remainingMinutes Min.", "$hours h $remainingMinutes min") else tr("$remainingMinutes Min.", "$remainingMinutes min")
}
