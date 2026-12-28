package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.enumOderNull
import com.trainingsapp.app.domain.motivation.Wochenregel
import java.time.LocalDate

/** Die Regeln einer Woche (siehe [Wochenregel]) — eine Zeile je Montag. */
@Entity(tableName = "week_rules")
data class WochenregelEntity(
    @PrimaryKey val wochenStart: LocalDate,
    val wochenziel: Int?,
    val ziel: String?,
    val einheitTage: Set<Weekday>,
    val aktivitaetTage: Set<Weekday>,
) {
    fun asModel() = Wochenregel(wochenziel, enumOderNull<TrainingsZiel>(ziel), einheitTage, aktivitaetTage)

    companion object {
        fun aus(wochenStart: LocalDate, regel: Wochenregel) =
            WochenregelEntity(wochenStart, regel.wochenziel, regel.ziel?.name, regel.einheitTage, regel.aktivitaetTage)
    }
}
