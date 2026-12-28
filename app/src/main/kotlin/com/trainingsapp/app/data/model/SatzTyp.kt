package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.tr

/**
 * Art eines Satzes. Die Regeln, was in Volumen und Rekorde einfließt, stehen bewusst nur hier,
 * damit Statistik, Rekorde, Ziele und Live-PR-Erkennung nie auseinanderlaufen.
 */
enum class SatzTyp(
    val anzeigename: String,
    val zaehltFuerVolumen: Boolean,
    val zaehltFuerPr: Boolean,
) {
    NORMAL("Normal", zaehltFuerVolumen = true, zaehltFuerPr = true),
    AUFWAERMSATZ(tr("Aufwärmsatz", "Warm-up set"), zaehltFuerVolumen = false, zaehltFuerPr = false),

    // Drop-Sätze laufen mit reduziertem Gewicht bei vielen Wiederholungen — als Rekord
    // gewertet würden sie unechte Wiederholungs-PRs erzeugen.
    DROPSATZ(tr("Drop-Set", "Drop set"), zaehltFuerVolumen = true, zaehltFuerPr = false),
    VERSAGEN(tr("Versagen", "Failure"), zaehltFuerVolumen = true, zaehltFuerPr = true),
    ;

    /** Radio-artiges Umschalten: erneutes Antippen des gewählten Typs führt zurück zu NORMAL. */
    fun umschaltenAuf(typ: SatzTyp): SatzTyp = if (this == typ) NORMAL else typ

    companion object {
        /** Als Chips angeboten; keiner ausgewählt bedeutet NORMAL. */
        val Sondertypen = listOf(AUFWAERMSATZ, DROPSATZ, VERSAGEN)

        fun fromStored(value: String?): SatzTyp =
            entries.firstOrNull { it.name == value } ?: NORMAL
    }
}
