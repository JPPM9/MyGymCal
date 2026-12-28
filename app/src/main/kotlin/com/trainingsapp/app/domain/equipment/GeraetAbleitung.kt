package com.trainingsapp.app.domain.equipment

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet

/**
 * Leitet das Gerät einer Übung aus Namen und Kategorie ab — für den Standard-Katalog und für Übungen, die vor
 * dem Orte-Feature entstanden sind. Bewusst vorsichtig: Was sich nicht eindeutig sagen lässt, bleibt `null`
 * („unbekannt“) und wird bei der Ort-Filterung nicht ausgeblendet. Im Übungsdialog lässt sich das Gerät ändern.
 */
object GeraetAbleitung {

    /** Katalog-Übungen, deren Name das Gerät nicht verrät. */
    private val BEKANNTE_NAMEN: Map<String, Geraet> = mapOf(
        "kreuzheben" to Geraet.LANGHANTEL,
        "rumänisches kreuzheben" to Geraet.LANGHANTEL,
        "frontkniebeugen" to Geraet.LANGHANTEL,
        "negativ-bankdrücken" to Geraet.LANGHANTEL,
        "enges bankdrücken" to Geraet.LANGHANTEL,
        "hip thrust" to Geraet.LANGHANTEL,
        "french press" to Geraet.LANGHANTEL,
        "t-bar rudern" to Geraet.LANGHANTEL,
        "scott-curls" to Geraet.LANGHANTEL,
        "goblet squat" to Geraet.KURZHANTEL,
        "seitheben" to Geraet.KURZHANTEL,
        "frontheben" to Geraet.KURZHANTEL,
        "vorgebeugtes seitheben" to Geraet.KURZHANTEL,
        "shrugs" to Geraet.KURZHANTEL,
        "arnold press" to Geraet.KURZHANTEL,
        "hammer-curls" to Geraet.KURZHANTEL,
        "überkopf-trizepsstrecken" to Geraet.KURZHANTEL,
        "ausfallschritte" to Geraet.KURZHANTEL,
        "bulgarian split squats" to Geraet.KURZHANTEL,
    )

    fun ableiten(name: String, kategorie: ExerciseCategory): Geraet? {
        val n = name.trim().lowercase()
        return when {
            "langhantel" in n -> Geraet.LANGHANTEL
            "kurzhantel" in n -> Geraet.KURZHANTEL
            "kettlebell" in n -> Geraet.KETTLEBELL
            n in BEKANNTE_NAMEN -> BEKANNTE_NAMEN.getValue(n)
            kategorie == ExerciseCategory.KABELZUG -> Geraet.KABELZUG
            kategorie == ExerciseCategory.MASCHINE -> Geraet.MASCHINE
            kategorie == ExerciseCategory.EIGENGEWICHT -> Geraet.KOERPERGEWICHT
            else -> null
        }
    }
}
