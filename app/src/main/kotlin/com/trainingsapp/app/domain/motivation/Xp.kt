package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.tr
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Stand auf der Level-Leiter: [xpImLevel] seit Levelbeginn, [xpBisNaechstes] bis zum nächsten Level. */
data class Fortschritt(
    val level: Int,
    val name: String,
    val xp: Int,
    val xpImLevel: Int,
    val xpBisNaechstes: Int,
) {
    val anteil: Float get() = xpImLevel.toFloat() / (xpImLevel + xpBisNaechstes)
}

/**
 * Punkte (XP) und Level. Alles wird aus der Historie berechnet, nichts gespeichert — gelöschte Trainings nehmen ihre
 * Punkte mit. Ernährung zählt bewusst nicht.
 */
object Xp {
    const val JE_EINHEIT = 50
    const val JE_ARBEITSSATZ = 2
    const val JE_REKORD = 25
    const val AKTIVITAET_MINUTEN_JE_PUNKT = 2
    const val AKTIVITAET_MAX_JE_TAG = 60
    const val JE_CHALLENGE = 30
    const val JE_TAGESZIEL = 10

    private val LEVEL_NAMEN = listOf(
        tr("Einsteiger", "Beginner"), tr("Aktiv", "Active"), tr("Dranbleiber", "Committed"), tr("Routinier", "Regular"), tr("Stammgast", "Gym regular"),
        tr("Ausdauernd", "Persistent"), tr("Fortgeschritten", "Advanced"), tr("Kraftvoll", "Powerful"), tr("Athlet", "Athlete"), tr("Meister", "Master"),
    )
    private val LETZTER_NAME = tr("Legende", "Legend")

    /** Eine abgeschlossene Einheit: Pauschale, Arbeitssätze (ohne Aufwärmsätze) und Rekorde (Übungen mit neuem Rekord). */
    fun einheit(arbeitssaetze: Int, rekorde: Int): Int =
        JE_EINHEIT + JE_ARBEITSSATZ * arbeitssaetze + JE_REKORD * rekorde

    /** 1 XP je 2 Minuten, höchstens [AKTIVITAET_MAX_JE_TAG] pro Tag. */
    fun aktivitaet(minutenAmTag: Int): Int = min(minutenAmTag / AKTIVITAET_MINUTEN_JE_PUNKT, AKTIVITAET_MAX_JE_TAG)

    /** Gesamt-XP, ab der [level] erreicht ist: 100 · (level − 1)^1,5 — Level 1 beginnt bei 0. */
    fun xpFuerLevel(level: Int): Int = if (level <= 1) 0 else (100.0 * (level - 1).toDouble().pow(1.5)).roundToInt()

    fun levelName(level: Int): String = LEVEL_NAMEN.getOrElse(level - 1) { LETZTER_NAME }

    fun fortschritt(xp: Int): Fortschritt {
        val punkte = xp.coerceAtLeast(0)
        var level = 1
        while (xpFuerLevel(level + 1) <= punkte) level++
        return Fortschritt(
            level = level,
            name = levelName(level),
            xp = punkte,
            xpImLevel = punkte - xpFuerLevel(level),
            xpBisNaechstes = xpFuerLevel(level + 1) - punkte,
        )
    }
}
