package com.trainingsapp.app.data.model

/** Ein Trainingsort mit den dort vorhandenen Geräten. */
data class Location(
    val id: Long = 0,
    val name: String,
    val geraete: Set<Geraet> = emptySet(),
) {
    /**
     * Ist die Übung hier machbar? Unbekanntes Gerät (null), Körpergewicht und „Sonstiges“ gehen immer —
     * lieber eine Übung zu viel anzeigen als eine blockieren, deren Gerät die App nur nicht kennt.
     */
    fun erlaubt(uebung: Exercise): Boolean {
        val geraet = uebung.geraet ?: return true
        return geraet == Geraet.KOERPERGEWICHT || geraet == Geraet.SONSTIGES || geraet in geraete
    }
}
