package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.MuscleGroup

/**
 * Bewegungsmuster statt fester Übungen: Jede Rolle hat Varianten je Ausrüstung (Namen aus dem
 * Standard-Katalog in SeedData). Leere Listen heißen „mit dieser Ausrüstung nicht sinnvoll“.
 * [grunduebung] steuert Satzschema und Reihenfolge (schwere Mehrgelenksübungen zuerst).
 * [fussball] markiert Rollen, die nur der Fußball-Plan nutzt ([FussballPlan]) — der allgemeine Plan-Generator überspringt sie.
 */
enum class UebungsRolle(
    val muskelgruppe: MuscleGroup,
    val grunduebung: Boolean,
    private val studio: List<String>,
    private val hanteln: List<String>,
    private val eigengewicht: List<String>,
    val fussball: Boolean = false,
) {
    KNIEBEUGE(MuscleGroup.BEINE, true, listOf("Kniebeugen (Langhantel)"), listOf("Goblet Squat"), listOf("Kniebeugen (Körpergewicht)")),
    HUEFTSTRECKUNG(MuscleGroup.BEINE, true, listOf("Rumänisches Kreuzheben"), listOf("Rumänisches Kreuzheben"), listOf("Glute Bridge")),
    BEIN_EINSEITIG(MuscleGroup.BEINE, false, listOf("Bulgarian Split Squats"), listOf("Bulgarian Split Squats"), listOf("Ausfallschritte")),
    BEINPRESSE(MuscleGroup.BEINE, false, listOf("Beinpresse"), listOf("Ausfallschritte"), listOf("Bulgarian Split Squats")),
    BEINBEUGER(MuscleGroup.BEINE, false, listOf("Beinbeuger (liegend)"), listOf("Hip Thrust"), listOf("Hyperextensions")),
    WADEN(MuscleGroup.BEINE, false, listOf("Wadenheben (stehend)"), emptyList(), emptyList()),
    HORIZONTAL_DRUECKEN(MuscleGroup.BRUST, true, listOf("Bankdrücken (Langhantel)"), listOf("Bankdrücken (Kurzhantel)"), listOf("Liegestütze")),
    SCHRAEG_DRUECKEN(MuscleGroup.BRUST, false, listOf("Schrägbankdrücken (Kurzhantel)"), listOf("Schrägbankdrücken (Kurzhantel)"), emptyList()),
    BRUST_ISOLATION(MuscleGroup.BRUST, false, listOf("Butterfly"), listOf("Fliegende (Kurzhantel)"), emptyList()),
    VERTIKAL_DRUECKEN(MuscleGroup.SCHULTERN, true, listOf("Schulterdrücken (Kurzhantel)"), listOf("Schulterdrücken (Kurzhantel)"), listOf("Pike-Liegestütze")),
    SEITHEBEN(MuscleGroup.SCHULTERN, false, listOf("Seitheben"), listOf("Seitheben"), emptyList()),
    HINTERE_SCHULTER(MuscleGroup.SCHULTERN, false, listOf("Face Pulls"), listOf("Vorgebeugtes Seitheben"), emptyList()),
    HORIZONTAL_ZIEHEN(MuscleGroup.RUECKEN, true, listOf("Langhantelrudern"), listOf("Kurzhantelrudern (einarmig)"), listOf("Umgekehrtes Rudern")),
    VERTIKAL_ZIEHEN(MuscleGroup.RUECKEN, true, listOf("Latzug (breiter Griff)"), emptyList(), listOf("Klimmzüge")),
    RUDERN_MASCHINE(MuscleGroup.RUECKEN, false, listOf("Rudern am Kabelzug"), listOf("Kurzhantelrudern (einarmig)"), listOf("Umgekehrtes Rudern")),
    BIZEPS(MuscleGroup.ARME, false, listOf("Bizeps-Curls (Kurzhantel)"), listOf("Bizeps-Curls (Kurzhantel)"), emptyList()),
    TRIZEPS(MuscleGroup.ARME, false, listOf("Trizepsdrücken am Kabelzug"), listOf("Überkopf-Trizepsstrecken"), listOf("Dips")),
    // Keine Plank: Halteübungen auf Zeit passen nicht ins Schema Sätze × Wiederholungen.
    BAUCH(MuscleGroup.BAUCH, false, listOf("Beinheben (hängend)"), listOf("Crunches"), listOf("Crunches")),

    // Nur Fußball-Plan: Athletik-Block, Lauf und Rumpf (Halteübungen auf Zeit)
    SPRUNG_VERTIKAL(MuscleGroup.BEINE, false, listOf("Box Jumps"), listOf("Sprungkniebeugen"), listOf("Sprungkniebeugen"), fussball = true),
    SPRUNG_KNIEBEUGE(MuscleGroup.BEINE, false, listOf("Sprungkniebeugen"), listOf("Sprungkniebeugen"), listOf("Sprungkniebeugen"), fussball = true),
    SPRUNG_WEIT(MuscleGroup.BEINE, false, listOf("Broad Jumps"), listOf("Broad Jumps"), listOf("Broad Jumps"), fussball = true),
    SPRINT(MuscleGroup.GANZKOERPER, false, listOf("Kurzsprints (30 m)"), listOf("Kurzsprints (30 m)"), listOf("Kurzsprints (30 m)"), fussball = true),
    INTERVALL_LAUF(MuscleGroup.GANZKOERPER, false, listOf("Intervall-Läufe"), listOf("Intervall-Läufe"), listOf("Intervall-Läufe"), fussball = true),
    SEILSPRINGEN(MuscleGroup.GANZKOERPER, false, listOf("Seilspringen"), listOf("Seilspringen"), listOf("Seilspringen"), fussball = true),
    NORDIC(MuscleGroup.BEINE, false, listOf("Nordic Curls"), listOf("Nordic Curls"), listOf("Nordic Curls"), fussball = true),
    RUMPF_STABI(MuscleGroup.BAUCH, false, listOf("Plank", "Seitstütz"), listOf("Plank", "Seitstütz"), listOf("Plank", "Seitstütz"), fussball = true),
    RUMPF_ROTATION(MuscleGroup.BAUCH, false, listOf("Pallof Press", "Seitstütz"), listOf("Seitstütz", "Plank"), listOf("Seitstütz", "Plank"), fussball = true),
    ;

    /** Schwere Beinarbeit: am Tag vor einem Fußballtag nicht eingeplant. */
    val schwereBeine: Boolean get() = this == KNIEBEUGE || this == HUEFTSTRECKUNG || this == BEINPRESSE

    fun varianten(ausruestung: Ausruestung): List<String> = when (ausruestung) {
        Ausruestung.STUDIO -> studio
        Ausruestung.HANTELN_ZUHAUSE -> hanteln
        Ausruestung.EIGENGEWICHT -> eigengewicht
    }
}

/** Ein Trainingstag der Vorlage. [proWoche] > 1 heißt: derselbe Plan an mehreren Tagen. */
data class VorlageTag(
    val name: String,
    val rollen: List<UebungsRolle>,
    val proWoche: Int = 1,
) {
    val schwereBeine: Boolean get() = rollen.any { it.schwereBeine }
    val istLauf: Boolean get() = UebungsRolle.INTERVALL_LAUF in rollen
}

data class PlanVorlage(
    val id: String,
    val name: String,
    val tage: List<VorlageTag>,
) {
    val einheitenProWoche: Int get() = tage.sumOf { it.proWoche }
}

/**
 * Katalog üblicher Aufteilungen (Ganzkörper, Oberkörper/Unterkörper, Push/Pull/Beine), wie sie
 * Trainingsratgeber für 2–6 Einheiten pro Woche empfehlen. Rollen je Tag nach Priorität sortiert —
 * bei weniger Zeit fallen die hinteren weg.
 */
object PlanTemplates {
    private val GANZKOERPER_A = VorlageTag(
        "Ganzkörper A",
        listOf(UebungsRolle.KNIEBEUGE, UebungsRolle.HORIZONTAL_DRUECKEN, UebungsRolle.HORIZONTAL_ZIEHEN, UebungsRolle.VERTIKAL_DRUECKEN, UebungsRolle.BEINBEUGER, UebungsRolle.BIZEPS, UebungsRolle.BAUCH),
    )
    private val GANZKOERPER_B = VorlageTag(
        "Ganzkörper B",
        listOf(UebungsRolle.HUEFTSTRECKUNG, UebungsRolle.VERTIKAL_ZIEHEN, UebungsRolle.SCHRAEG_DRUECKEN, UebungsRolle.BEIN_EINSEITIG, UebungsRolle.SEITHEBEN, UebungsRolle.TRIZEPS, UebungsRolle.BAUCH),
    )
    private val GANZKOERPER_C = VorlageTag(
        "Ganzkörper C",
        listOf(UebungsRolle.BEINPRESSE, UebungsRolle.HORIZONTAL_DRUECKEN, UebungsRolle.RUDERN_MASCHINE, UebungsRolle.HINTERE_SCHULTER, UebungsRolle.BEINBEUGER, UebungsRolle.TRIZEPS, UebungsRolle.BIZEPS),
    )
    private val OBERKOERPER = VorlageTag(
        "Oberkörper",
        listOf(UebungsRolle.HORIZONTAL_DRUECKEN, UebungsRolle.HORIZONTAL_ZIEHEN, UebungsRolle.VERTIKAL_DRUECKEN, UebungsRolle.VERTIKAL_ZIEHEN, UebungsRolle.SEITHEBEN, UebungsRolle.BIZEPS, UebungsRolle.TRIZEPS),
    )
    private val UNTERKOERPER = VorlageTag(
        "Unterkörper",
        listOf(UebungsRolle.KNIEBEUGE, UebungsRolle.HUEFTSTRECKUNG, UebungsRolle.BEIN_EINSEITIG, UebungsRolle.BEINBEUGER, UebungsRolle.WADEN, UebungsRolle.BAUCH, UebungsRolle.BEINPRESSE),
    )
    private val PUSH = VorlageTag(
        "Push",
        listOf(UebungsRolle.HORIZONTAL_DRUECKEN, UebungsRolle.VERTIKAL_DRUECKEN, UebungsRolle.SCHRAEG_DRUECKEN, UebungsRolle.SEITHEBEN, UebungsRolle.TRIZEPS, UebungsRolle.BRUST_ISOLATION, UebungsRolle.BAUCH),
    )
    private val PULL = VorlageTag(
        "Pull",
        listOf(UebungsRolle.VERTIKAL_ZIEHEN, UebungsRolle.HORIZONTAL_ZIEHEN, UebungsRolle.RUDERN_MASCHINE, UebungsRolle.HINTERE_SCHULTER, UebungsRolle.BIZEPS, UebungsRolle.BAUCH, UebungsRolle.HUEFTSTRECKUNG),
    )
    private val BEINE = VorlageTag(
        "Beine",
        listOf(UebungsRolle.KNIEBEUGE, UebungsRolle.HUEFTSTRECKUNG, UebungsRolle.BEINPRESSE, UebungsRolle.BEINBEUGER, UebungsRolle.BEIN_EINSEITIG, UebungsRolle.WADEN, UebungsRolle.BAUCH),
    )

    val GANZKOERPER_AB = PlanVorlage("gk_ab", "Ganzkörper A/B", listOf(GANZKOERPER_A, GANZKOERPER_B))
    val OK_UK_2 = PlanVorlage("ok_uk_2", "Oberkörper/Unterkörper", listOf(OBERKOERPER, UNTERKOERPER))
    val GANZKOERPER_ABC = PlanVorlage("gk_abc", "Ganzkörper A/B/C", listOf(GANZKOERPER_A, GANZKOERPER_B, GANZKOERPER_C))
    val OK_UK_GK = PlanVorlage(
        "ok_uk_gk",
        "Oberkörper/Unterkörper + Ganzkörper",
        listOf(OBERKOERPER, UNTERKOERPER, GANZKOERPER_A.copy(name = "Ganzkörper")),
    )
    val OK_UK_4 = PlanVorlage(
        "ok_uk_4",
        "Oberkörper/Unterkörper",
        listOf(OBERKOERPER.copy(proWoche = 2), UNTERKOERPER.copy(proWoche = 2)),
    )
    val PPL_GK = PlanVorlage("ppl_gk", "Push/Pull/Beine + Ganzkörper", listOf(PUSH, PULL, BEINE, GANZKOERPER_A.copy(name = "Ganzkörper")))
    val OK_UK_PPL = PlanVorlage("ok_uk_ppl", "Oberkörper/Unterkörper + Push/Pull/Beine", listOf(OBERKOERPER, UNTERKOERPER, PUSH, PULL, BEINE))
    val PPL_2 = PlanVorlage(
        "ppl_2",
        "Push/Pull/Beine ×2",
        listOf(PUSH.copy(proWoche = 2), PULL.copy(proWoche = 2), BEINE.copy(proWoche = 2)),
    )

    val ALLE = listOf(GANZKOERPER_AB, OK_UK_2, GANZKOERPER_ABC, OK_UK_GK, OK_UK_4, PPL_GK, OK_UK_PPL, PPL_2)
}
