package com.trainingsapp.app.data.backup

import com.trainingsapp.app.data.local.Converters
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.BodyMetricQuelle
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.Weekday
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializationTest {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `Import lehnt unsinnige Jahre ab und nimmt normale an`() {
        assertEquals(2026, WaterDayBackup("2026-12-27", 500).toEntity().datum.year)
        for (datum in listOf("-999999999-01-01", "+999999999-12-31")) {
            assertTrue(datum, runCatching { WaterDayBackup(datum, 500).toEntity() }.exceptionOrNull() is IllegalArgumentException)
        }
        fun erfolg(millis: Long) = UnlockedAchievementBackup("erstes_training", millis).toEntity()
        assertEquals(0L, erfolg(0).freigeschaltetAm.toEpochMilli())
        for (millis in listOf(Long.MIN_VALUE, Long.MAX_VALUE)) {
            assertTrue("$millis", runCatching { erfolg(millis) }.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun `Export schreibt formatVersion immer mit in die JSON-Datei`() {
        val data = BackupData(
            formatVersion = BackupData.AKTUELLE_VERSION,
            exportedAtEpochMillis = 123L,
            exercises = emptyList(),
            trainingPlans = emptyList(),
            planExercises = emptyList(),
            workoutSessions = emptyList(),
            setEntries = emptyList(),
            settings = SettingsBackup(),
        )
        val encoded = json.encodeToString(data)
        val obj = json.parseToJsonElement(encoded).jsonObject
        assertTrue("formatVersion muss im Export stehen", "formatVersion" in obj)
        assertEquals(BackupData.AKTUELLE_VERSION, obj["formatVersion"]!!.jsonPrimitive.content.toInt())
        assertTrue("settings muss im Export stehen", "settings" in obj)
    }

    @Test
    fun `BackupData ohne formatVersion-Feld faellt sicher auf Version 1 zurueck`() {
        val roh = """
            {"exportedAtEpochMillis":0,"exercises":[],"trainingPlans":[],"planExercises":[],"workoutSessions":[],"setEntries":[]}
        """.trimIndent()
        val parsed = json.decodeFromString<BackupData>(roh)
        assertEquals(1, parsed.formatVersion)
    }

    @Test
    fun `unbekannte Enums in Converters und BackupMappers stuerzen nicht ab`() {
        val converters = Converters()
        assertEquals(MuscleGroup.GANZKOERPER, converters.toMuscleGroup("UNBEKANNT"))
        assertEquals(ExerciseCategory.SONSTIGES, converters.toExerciseCategory("UNBEKANNT"))
        assertEquals(setOf(Weekday.MONTAG), converters.toWeekdaySet("MONTAG,NEUER_TAG"))
        assertEquals(Geschlecht.MANN, converters.toGeschlecht("UNBEKANNT"))
        assertEquals(BerufAktivitaet.SITZEND, converters.toBerufAktivitaet("UNBEKANNT"))
        assertEquals(Sportart.SONSTIGES, converters.toSportart("UNBEKANNT"))
        assertEquals(Intensitaet.MODERAT, converters.toIntensitaet("UNBEKANNT"))
        assertNull(converters.toErnaehrungszielNullable("UNBEKANNT"))
        assertEquals(BodyMetricQuelle.MANUELL, converters.toBodyMetricQuelle("UNBEKANNT"))
        assertEquals(GoalTyp.MANUELL, converters.toGoalTyp("UNBEKANNT"))
        assertEquals(GoalRichtung.AUFWAERTS, converters.toGoalRichtung("UNBEKANNT"))

        val ex = ExerciseBackup(1, "Test", "UNBEKANNT", null, "UNBEKANNT", null, false, 0L, geraet = "UNBEKANNT").toEntity()
        assertEquals(MuscleGroup.GANZKOERPER, ex.muskelgruppe)
        assertEquals(ExerciseCategory.SONSTIGES, ex.kategorie)
        assertNull(ex.geraet)

        val plan = TrainingPlanBackup(1, "Plan", null, null, listOf("FREITAG", "NEUER_TAG"), false, 0L, 0L).toEntity()
        assertEquals(setOf(Weekday.FREITAG), plan.wochentage)
    }
}
