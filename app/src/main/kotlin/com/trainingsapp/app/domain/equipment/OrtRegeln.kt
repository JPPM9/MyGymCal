package com.trainingsapp.app.domain.equipment

import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.Location

/** Regeln rund um Orte: welche Ausrüstungsstufe ein Ort ergibt und welche Übungen dort als Ersatz taugen. */
object OrtRegeln {

    /**
     * Grobe Einordnung für die Planvorschläge: Langhantel plus Maschine oder Kabelzug = Studio; Hanteln
     * (Kurz-, Langhantel, Kettlebell) ohne Studio-Ausstattung = Hanteln zuhause; sonst nur Eigengewicht.
     */
    fun ausruestung(ort: Location): Ausruestung = when {
        Geraet.LANGHANTEL in ort.geraete && (Geraet.MASCHINE in ort.geraete || Geraet.KABELZUG in ort.geraete) -> Ausruestung.STUDIO
        ort.geraete.any { it == Geraet.KURZHANTEL || it == Geraet.LANGHANTEL || it == Geraet.KETTLEBELL } -> Ausruestung.HANTELN_ZUHAUSE
        else -> Ausruestung.EIGENGEWICHT
    }

    const val MAX_ALTERNATIVEN = 8

    /**
     * Ersatz für eine Übung, deren Gerät besetzt ist oder fehlt: gleiche Muskelgruppe, gleiche Art (Zeit oder
     * Wiederholungen), am Ort machbar, nicht archiviert. Gleiche Untergruppe zuerst, dann anderes Gerät als die
     * Ausgangsübung (sonst wäre es dasselbe Problem), dann nach Namen.
     */
    fun alternativen(aktuelle: Exercise, alle: List<Exercise>, ort: Location?): List<Exercise> =
        alle.asSequence()
            .filter { it.id != aktuelle.id && !it.istArchiviert }
            .filter { it.muskelgruppe == aktuelle.muskelgruppe && it.istZeitbasiert == aktuelle.istZeitbasiert }
            .filter { ort?.erlaubt(it) ?: true }
            .sortedWith(
                compareBy<Exercise>(
                    { !(it.untergruppe != null && it.untergruppe.equals(aktuelle.untergruppe, ignoreCase = true)) },
                    { it.geraet != null && it.geraet == aktuelle.geraet },
                    { it.name.lowercase() },
                ),
            )
            .take(MAX_ALTERNATIVEN)
            .toList()
}
