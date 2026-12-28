package com.trainingsapp.app.domain.equipment

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.core.common.formatKg
import kotlin.math.abs

data class PlateLoad(
    val stangenGewichtKg: Double,
    /** Scheiben für EINE Seite der Stange, absteigend sortiert. */
    val scheibenProSeite: List<Double>,
    /** Tatsächlich erreichtes Gesamtgewicht — kann unter dem Zielgewicht liegen. */
    val erreichtesGewichtKg: Double,
)

object PlateCalculator {

    /** In deutschen Gyms übliche Scheiben. Stückzahlen bleiben bewusst unberücksichtigt. */
    val StandardScheiben = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    const val STANDARD_STANGE_KG = 20.0

    private const val TOLERANZ = 0.001

    /** Klassische Langhantel-Übungen, deren Name die Langhantel nicht nennt. */
    private val LANGHANTEL_OHNE_NAMENSHINWEIS = setOf(
        "kreuzheben", "rumänisches kreuzheben", "frontkniebeugen", "negativ-bankdrücken", "enges bankdrücken", "hip thrust",
    )

    private val KATALOG_ANDERE_STANGE = Regex(
        "EZ|Landmine|Jammer|Long_Bar|T-Bar|Smith|Lying_Triceps_Press|Lying_Close-Grip_Barbell|Reverse_Barbell_Preacher|Spider_Curl|Bodyweight_Flyes",
    )

    /**
     * Die Scheiben-Anzeige ergibt nur an der Langhantel Sinn — nicht bei Kurzhanteln, Maschinen
     * oder Kabelzügen. Eigene Übungen zählen, wenn „Langhantel“ im Namen steht; Katalog-Übungen
     * (englische Namen) über ihr Gerät, außer mit SZ-Stange, T-Bar oder Multipresse.
     */
    fun istLanghantelUebung(name: String, kategorie: ExerciseCategory, geraet: Geraet? = null, katalogId: String? = null): Boolean {
        if (kategorie != ExerciseCategory.FREIHANTEL) return false
        if (katalogId != null) return geraet == Geraet.LANGHANTEL && !KATALOG_ANDERE_STANGE.containsMatchIn(katalogId)
        val normiert = name.trim().lowercase()
        if ("kurzhantel" in normiert) return false
        return "langhantel" in normiert || normiert in LANGHANTEL_OHNE_NAMENSHINWEIS
    }

    /**
     * Verteilt das Zielgewicht auf Scheiben pro Seite. Liefert `null`, wenn das Ziel unter dem
     * Stangengewicht liegt — dann gibt es nichts zu laden.
     *
     * Greedy ist hier korrekt statt nur bequem: die üblichen Scheibengrößen sind so gestaffelt,
     * dass die jeweils größte passende Scheibe nie zu einer schlechteren Lösung führt.
     */
    fun berechne(
        zielGewichtKg: Double,
        stangenGewichtKg: Double = STANDARD_STANGE_KG,
        verfuegbareScheiben: List<Double> = StandardScheiben,
    ): PlateLoad? {
        if (zielGewichtKg < stangenGewichtKg - TOLERANZ) return null

        var restProSeite = (zielGewichtKg - stangenGewichtKg) / 2.0
        val scheiben = mutableListOf<Double>()
        for (scheibe in verfuegbareScheiben.sortedDescending()) {
            while (restProSeite >= scheibe - TOLERANZ) {
                scheiben += scheibe
                restProSeite -= scheibe
            }
        }

        return PlateLoad(
            stangenGewichtKg = stangenGewichtKg,
            scheibenProSeite = scheiben,
            erreichtesGewichtKg = stangenGewichtKg + scheiben.sum() * 2.0,
        )
    }
}

/** "2×20 · 1×2,5" — gleiche Scheiben zusammengefasst, größte zuerst. */
fun PlateLoad.scheibenText(): String = scheibenProSeite
    .groupingBy { it }
    .eachCount()
    .entries
    .sortedByDescending { it.key }
    .joinToString(" · ") { (scheibe, anzahl) -> "$anzahl×${scheibe.formatKg()}" }

fun PlateLoad.weichtVomZielAb(zielGewichtKg: Double): Boolean =
    abs(erreichtesGewichtKg - zielGewichtKg) > 0.001
