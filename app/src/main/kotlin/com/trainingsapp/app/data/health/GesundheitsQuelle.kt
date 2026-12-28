package com.trainingsapp.app.data.health

import com.trainingsapp.app.domain.health.GesundheitsDaten

enum class GesundheitsStatus {
    /** Health Connect gibt es auf diesem Gerät nicht (Android ≤ 13 ohne die App) — der Bereich bleibt ausgeblendet. */
    NICHT_VERFUEGBAR,

    /** Die Health-Connect-App muss erst aktualisiert werden. */
    UPDATE_NOETIG,
    BEREIT,
}

/** Lesezugriff auf Gesundheitsdaten. Hinter einer Schnittstelle, damit Tests ohne Health Connect laufen. */
interface GesundheitsQuelle {
    fun status(): GesundheitsStatus

    /** Die Berechtigungen, die die App braucht (nur Lesen). */
    val benoetigteBerechtigungen: Set<String>

    suspend fun gewaehrteBerechtigungen(): Set<String>

    /** Liest Schritte/Schlaf der letzten [tage] abgeschlossenen Tage und Gewichtsmessungen der letzten 30 Tage. */
    suspend fun lese(tage: Int = 14): GesundheitsDaten
}
