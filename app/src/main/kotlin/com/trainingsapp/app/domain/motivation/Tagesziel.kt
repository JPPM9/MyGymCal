package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import java.time.LocalDate

enum class TageszielArt { EINHEIT, AKTIVITAET, RUHETAG }

/** Das eine Ziel des Tages; [stand] nur, solange es noch läuft (z. B. „5 von 20 Min.“). */
data class Tagesziel(val art: TageszielArt, val titel: String, val erreicht: Boolean, val stand: String? = null)

/** Ein Ziel pro Tag, automatisch aus Training und Aktivitäten abgehakt. */
object TageszielRechner {
    const val RUHETAG_MINUTEN = 20

    // shortcut: Schritte gibt es nur als Durchschnitt (Health Connect), nicht je Tag — der Ruhetag nutzt 20 Min. Aktivität.
    fun art(tag: LocalDate, plaene: List<TrainingPlan>, profil: TrainingProfile?): TageszielArt = Wochenregel.aus(plaene, profil).art(tag)

    fun berechne(
        tag: LocalDate,
        plaene: List<TrainingPlan>,
        profil: TrainingProfile?,
        einheitGemacht: Boolean,
        aktivMinuten: Int,
    ): Tagesziel = berechne(tag, Wochenregel.aus(plaene, profil), einheitGemacht, aktivMinuten)

    /** Eine abgeschlossene Einheit erfüllt an jedem Tag das Ziel; [aktivMinuten] sind die eingetragenen Aktivitätsminuten. */
    fun berechne(tag: LocalDate, regel: Wochenregel, einheitGemacht: Boolean, aktivMinuten: Int): Tagesziel {
        val art = regel.art(tag)
        val erreicht = einheitGemacht || when (art) {
            TageszielArt.EINHEIT -> false
            TageszielArt.AKTIVITAET -> aktivMinuten > 0
            TageszielArt.RUHETAG -> aktivMinuten >= RUHETAG_MINUTEN
        }
        return Tagesziel(
            art = art,
            titel = when (art) {
                TageszielArt.EINHEIT -> tr("Einheit machen", "Do a workout")
                TageszielArt.AKTIVITAET -> tr("Aktivität eintragen", "Log activity")
                TageszielArt.RUHETAG -> tr("$RUHETAG_MINUTEN Min. Aktivität", "$RUHETAG_MINUTEN min of activity")
            },
            erreicht = erreicht,
            stand = if (!erreicht && art == TageszielArt.RUHETAG && aktivMinuten > 0) tr("$aktivMinuten von $RUHETAG_MINUTEN Min.", "$aktivMinuten of $RUHETAG_MINUTEN min") else null,
        )
    }
}
