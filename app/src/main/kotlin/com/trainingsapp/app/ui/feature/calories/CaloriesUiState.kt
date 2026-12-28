package com.trainingsapp.app.ui.feature.calories

import java.time.LocalDate
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatOrEmpty
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.domain.calories.CalibrationResult
import com.trainingsapp.app.domain.calories.CalorieResult

/** Editierbare Formularfelder als Strings (für freie Eingabe inkl. Komma). */
data class CaloriesForm(
    val geschlecht: Geschlecht = Geschlecht.MANN,
    val alter: String = "",
    val groesse: String = "",
    val gewicht: String = "",
    val zielgewicht: String = "",
    val koerperfett: String = "",
    val muskelmasse: String = "",
    val bauchumfang: String = "",
    val halsumfang: String = "",
    val hueftumfang: String = "",
    val beruf: BerufAktivitaet = BerufAktivitaet.SITZEND,
    val schritte: String = "",
    val schlaf: String = "",
    /** Vom Nutzer gewähltes Ziel — die Ergebnis-Karte zeigt dann dessen kcal/Makros
     * statt nur des TDEE. Wird sofort gespeichert, nicht debounced wie Textfelder. */
    val aktivesZiel: Ernaehrungsziel? = null,
)

data class CaloriesUiState(
    val form: CaloriesForm = CaloriesForm(),
    val activities: List<ActivityEntry> = emptyList(),
    val result: CalorieResult? = null,
    val calibration: CalibrationResult? = null,
    /** Richtwert, der nach „Übernehmen“ gälte; null = nichts zu übernehmen. */
    val vorschlagKalorien: Int? = null,
    val kcalAnpassung: Int = 0,
    val angepasstSeit: LocalDate? = null,
    /** Eine gespeicherte Korrektur gehört zu deutlich anderen Angaben und zählt gerade nicht. */
    val korrekturRuht: Boolean = false,
    /** Gerade übernommen: Der Knopf stellt den Stand davor wieder her. */
    val kannRueckgaengig: Boolean = false,
    /** Heute Trainingstag? Entscheidet, welches der beiden Tagesziele hervorgehoben wird; null = unbekannt. */
    val heuteIstTrainingstag: Boolean? = null,
    val isLoading: Boolean = true,
)

/** Für die Berechnung zwingend nötige Felder, die noch fehlen (leer oder unlesbar). */
fun CaloriesForm.missingRequiredFields(): List<String> = buildList {
    if (alter.toIntOrNull() == null) add(tr("Alter", "Age"))
    if (groesse.parseGermanDouble() == null) add(tr("Größe", "Height"))
    if (gewicht.parseGermanDouble() == null) add(tr("Gewicht", "Weight"))
}

fun CaloriesForm.toProfile(): UserProfile = UserProfile(
    geschlecht = geschlecht,
    alterJahre = alter.toIntOrNull(),
    koerpergroesseCm = groesse.parseGermanDouble(),
    gewichtKg = gewicht.parseGermanDouble(),
    zielgewichtKg = zielgewicht.parseGermanDouble(),
    koerperfettProzent = koerperfett.parseGermanDouble(),
    muskelmasseKg = muskelmasse.parseGermanDouble(),
    bauchumfangCm = bauchumfang.parseGermanDouble(),
    halsumfangCm = halsumfang.parseGermanDouble(),
    hueftumfangCm = hueftumfang.parseGermanDouble(),
    berufAktivitaet = beruf,
    schritteProTag = schritte.toIntOrNull(),
    schlafstundenProNacht = schlaf.parseGermanDouble(),
    aktivesZiel = aktivesZiel,
)

fun UserProfile.toForm(): CaloriesForm = CaloriesForm(
    geschlecht = geschlecht,
    alter = alterJahre?.toString().orEmpty(),
    groesse = koerpergroesseCm.formatOrEmpty(),
    gewicht = gewichtKg.formatOrEmpty(),
    zielgewicht = zielgewichtKg.formatOrEmpty(),
    koerperfett = koerperfettProzent.formatOrEmpty(),
    muskelmasse = muskelmasseKg.formatOrEmpty(),
    bauchumfang = bauchumfangCm.formatOrEmpty(),
    halsumfang = halsumfangCm.formatOrEmpty(),
    hueftumfang = hueftumfangCm.formatOrEmpty(),
    beruf = berufAktivitaet,
    schritte = schritteProTag?.toString().orEmpty(),
    schlaf = schlafstundenProNacht.formatOrEmpty(),
    aktivesZiel = aktivesZiel,
)
