package com.trainingsapp.app.data.local

import androidx.room.TypeConverter
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.BodyMetricQuelle
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.enumOder
import com.trainingsapp.app.data.model.enumOderNull
import java.time.Instant
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun fromMuscleGroup(value: MuscleGroup): String = value.name

    @TypeConverter
    fun toMuscleGroup(value: String): MuscleGroup = enumOder(value, MuscleGroup.GANZKOERPER)

    @TypeConverter
    fun fromExerciseCategory(value: ExerciseCategory): String = value.name

    @TypeConverter
    fun toExerciseCategory(value: String): ExerciseCategory = enumOder(value, ExerciseCategory.SONSTIGES)

    @TypeConverter
    fun fromWeekdaySet(value: Set<Weekday>): String = value.joinToString(",") { it.name }

    @TypeConverter
    fun toWeekdaySet(value: String): Set<Weekday> =
        if (value.isBlank()) emptySet() else value.split(",").mapNotNull { enumOderNull<Weekday>(it) }.toSet()

    @TypeConverter
    fun fromGeschlecht(value: Geschlecht): String = value.name

    @TypeConverter
    fun toGeschlecht(value: String): Geschlecht = enumOder(value, Geschlecht.MANN)

    @TypeConverter
    fun fromBerufAktivitaet(value: BerufAktivitaet): String = value.name

    @TypeConverter
    fun toBerufAktivitaet(value: String): BerufAktivitaet = enumOder(value, BerufAktivitaet.SITZEND)

    @TypeConverter
    fun fromSportart(value: Sportart): String = value.name

    @TypeConverter
    fun toSportart(value: String): Sportart = enumOder(value, Sportart.SONSTIGES)

    @TypeConverter
    fun fromIntensitaet(value: Intensitaet): String = value.name

    @TypeConverter
    fun toIntensitaet(value: String): Intensitaet = enumOder(value, Intensitaet.MODERAT)

    @TypeConverter
    fun fromEmaehrungszielNullable(value: Ernaehrungsziel?): String? = value?.name

    @TypeConverter
    fun toErnaehrungszielNullable(value: String?): Ernaehrungsziel? = enumOderNull<Ernaehrungsziel>(value)

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromBodyMetricQuelle(value: BodyMetricQuelle): String = value.name

    @TypeConverter
    fun toBodyMetricQuelle(value: String): BodyMetricQuelle = enumOder(value, BodyMetricQuelle.MANUELL)

    @TypeConverter
    fun fromGeraet(value: Geraet?): String? = value?.name

    // Unbekannte Werte (z. B. aus einer neueren App-Version) werden zu „unbekannt“ statt zum Absturz.
    @TypeConverter
    fun toGeraet(value: String?): Geraet? = enumOderNull<Geraet>(value)

    @TypeConverter
    fun fromGeraetSet(value: Set<Geraet>): String = value.joinToString(",") { it.name }

    @TypeConverter
    fun toGeraetSet(value: String): Set<Geraet> =
        value.split(",").mapNotNull { enumOderNull<Geraet>(it) }.toSet()

    @TypeConverter
    fun fromMahlzeit(value: Mahlzeit): String = value.name

    @TypeConverter
    fun toMahlzeit(value: String): Mahlzeit = enumOder(value, Mahlzeit.SNACKS)

    @TypeConverter
    fun fromLebensmittelQuelle(value: LebensmittelQuelle): String = value.name

    @TypeConverter
    fun toLebensmittelQuelle(value: String): LebensmittelQuelle = enumOder(value, LebensmittelQuelle.EIGEN)

    @TypeConverter
    fun fromGoalTyp(value: GoalTyp): String = value.name

    @TypeConverter
    fun toGoalTyp(value: String): GoalTyp = enumOder(value, GoalTyp.MANUELL)

    @TypeConverter
    fun fromGoalRichtung(value: GoalRichtung): String = value.name

    @TypeConverter
    fun toGoalRichtung(value: String): GoalRichtung = enumOder(value, GoalRichtung.AUFWAERTS)
}
