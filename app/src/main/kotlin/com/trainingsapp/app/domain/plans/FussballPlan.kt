package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.domain.plans.UebungsRolle.BEIN_EINSEITIG
import com.trainingsapp.app.domain.plans.UebungsRolle.HORIZONTAL_DRUECKEN
import com.trainingsapp.app.domain.plans.UebungsRolle.HORIZONTAL_ZIEHEN
import com.trainingsapp.app.domain.plans.UebungsRolle.HUEFTSTRECKUNG
import com.trainingsapp.app.domain.plans.UebungsRolle.INTERVALL_LAUF
import com.trainingsapp.app.domain.plans.UebungsRolle.KNIEBEUGE
import com.trainingsapp.app.domain.plans.UebungsRolle.NORDIC
import com.trainingsapp.app.domain.plans.UebungsRolle.RUMPF_ROTATION
import com.trainingsapp.app.domain.plans.UebungsRolle.RUMPF_STABI
import com.trainingsapp.app.domain.plans.UebungsRolle.SEILSPRINGEN
import com.trainingsapp.app.domain.plans.UebungsRolle.SPRINT
import com.trainingsapp.app.domain.plans.UebungsRolle.SPRUNG_KNIEBEUGE
import com.trainingsapp.app.domain.plans.UebungsRolle.SPRUNG_VERTIKAL
import com.trainingsapp.app.domain.plans.UebungsRolle.SPRUNG_WEIT
import com.trainingsapp.app.domain.plans.UebungsRolle.VERTIKAL_DRUECKEN
import com.trainingsapp.app.domain.plans.UebungsRolle.VERTIKAL_ZIEHEN

/**
 * Plan für „Muskeln, Definition und Fußball-Athletik“: Jede Krafteinheit beginnt mit einem Athletik-Block
 * (Sprünge und Sprints, wenige Wiederholungen, volle Pausen), danach moderate Kraft (3 Sätze, keine
 * Hypertrophie-Maximierung); dazu genau eine Lauf-/Intervall-Einheit. Die Wochentage meiden die
 * Fußballtage und legen schwere Beineinheiten nie auf den Tag davor.
 */
internal object FussballPlan {

    /** Neben 2–3 Fußballtagen sind mehr Einheiten kaum erholbar. */
    const val MAX_EINHEITEN = 5
    private const val MIN_KRAFTUEBUNGEN = 2

    private val BLOCK_UNTEN = listOf(SPRUNG_VERTIKAL, SPRUNG_WEIT, SPRINT)
    private val BLOCK_OBEN = listOf(SPRUNG_KNIEBEUGE, SPRUNG_WEIT, SPRINT)

    // Rollen nach Priorität: bei knapper Zeit fallen die hinteren weg, der Athletik-Block nie.
    private val UNTEN = VorlageTag("Kraft Unterkörper", BLOCK_UNTEN + listOf(KNIEBEUGE, HUEFTSTRECKUNG, BEIN_EINSEITIG, RUMPF_STABI, NORDIC))
    private val OBEN = VorlageTag(
        "Kraft Oberkörper",
        BLOCK_OBEN + listOf(HORIZONTAL_DRUECKEN, HORIZONTAL_ZIEHEN, VERTIKAL_DRUECKEN, VERTIKAL_ZIEHEN, RUMPF_ROTATION),
    )
    private val GANZ = VorlageTag(
        "Kraft Ganzkörper",
        BLOCK_UNTEN + listOf(KNIEBEUGE, HORIZONTAL_DRUECKEN, HORIZONTAL_ZIEHEN, BEIN_EINSEITIG, RUMPF_STABI, HUEFTSTRECKUNG, VERTIKAL_DRUECKEN),
    )
    private val LAUF = VorlageTag("Lauf & Intervalle", listOf(INTERVALL_LAUF, SEILSPRINGEN, RUMPF_STABI, RUMPF_ROTATION))

    private val PFLICHT = setOf(SPRUNG_VERTIKAL, SPRUNG_KNIEBEUGE, SPRUNG_WEIT, SPRINT, INTERVALL_LAUF)

    fun vorlage(einheiten: Int): PlanVorlage {
        val n = einheiten.coerceIn(2, MAX_EINHEITEN)
        val tage = when (n) {
            2 -> listOf(GANZ, LAUF)
            3 -> listOf(UNTEN, OBEN, LAUF)
            4 -> listOf(UNTEN, OBEN, GANZ, LAUF)
            else -> listOf(UNTEN, OBEN.copy(proWoche = 2), GANZ, LAUF)
        }
        return PlanVorlage("fb_$n", "Sport-Athletik", tage)
    }

    private data class Vorgabe(
        val saetze: Int,
        val wiederholungen: String,
        val pausenSekunden: Int,
        val aufbauSekunden: Int = DauerSchaetzer.UEBUNG_SEKUNDEN,
        val satzSekunden: Int = DauerSchaetzer.SATZ_SEKUNDEN,
        val zeitbasiert: Boolean = false,
    )

    private val SPRUNG = Vorgabe(3, "5", 60, aufbauSekunden = 30, satzSekunden = 15)

    /** Zeitübungen zählen Sekunden, Sprünge und Sprints wenige Wiederholungen mit vollen Pausen. */
    private val BESONDERE = mapOf(
        "Box Jumps" to SPRUNG,
        "Sprungkniebeugen" to SPRUNG,
        "Broad Jumps" to SPRUNG,
        "Kurzsprints (30 m)" to Vorgabe(6, "30 m", 60, aufbauSekunden = 30, satzSekunden = 15),
        // Einlaufen zählt als Aufbau.
        "Intervall-Läufe" to Vorgabe(6, "60", 90, aufbauSekunden = 300, satzSekunden = 60, zeitbasiert = true),
        "Seilspringen" to Vorgabe(3, "60", 45, aufbauSekunden = 60, satzSekunden = 60, zeitbasiert = true),
        "Plank" to Vorgabe(3, "40", 45, aufbauSekunden = 60, satzSekunden = 40, zeitbasiert = true),
        "Seitstütz" to Vorgabe(3, "30", 45, aufbauSekunden = 60, satzSekunden = 30, zeitbasiert = true),
        "Nordic Curls" to Vorgabe(3, "5–6", 90),
    )

    /** Sprünge, Sprints, Läufe und Halteübungen brauchen andere Zeiten als Geräteübungen — auch für Pläne aus der Liste. */
    fun umfang(name: String, saetze: Int, pausenSekunden: Int?): UebungsUmfang =
        BESONDERE[name]?.let { UebungsUmfang(saetze, pausenSekunden, it.aufbauSekunden, it.satzSekunden) }
            ?: UebungsUmfang(saetze, pausenSekunden)

    private fun vorgabe(rolle: UebungsRolle, name: String): Vorgabe =
        BESONDERE[name] ?: if (rolle.grunduebung) Vorgabe(3, "6–8", 120) else Vorgabe(3, "8–10", 90)

    fun vorschlag(profil: TrainingProfile, tempoFaktor: Double): PlanVorschlag {
        val ausruestung = profil.ausruestung ?: Ausruestung.STUDIO
        val gewuenscht = (profil.einheitenProWoche ?: 3).coerceIn(TrainingProfile.EINHEITEN_OPTIONEN)
        // Sind (fast) alle Tage Fußballtage, lässt sich nichts drumherum planen.
        val fussball = profil.fussballTage.takeIf { Weekday.entries.size - it.size >= 2 }.orEmpty()
        val einheiten = minOf(gewuenscht, MAX_EINHEITEN, Weekday.entries.size - fussball.size)
        val vorlage = vorlage(einheiten)
        val budgetSekunden = (profil.minutenProEinheit ?: 60) * 60

        val gebaut = vorlage.tage.map { tag -> baueTag(tag, ausruestung, budgetSekunden, tempoFaktor) }

        val reihenfolge = PlanRecommender.einheitenReihenfolge(vorlage)
        val tage = verteileWochentage(reihenfolge.map { vorlage.tage[it] }, profil.bevorzugteTage, fussball)
        val vorschlagTage = vorlage.tage.mapIndexed { index, tag ->
            val slots = reihenfolge.indices.filter { reihenfolge[it] == index }
            VorschlagTag(
                name = tag.name,
                wochentage = slots.map { tage[it] }.sortedBy { it.ordinal },
                uebungen = gebaut[index],
                geschaetzteMinuten = DauerSchaetzer.minuten(gebaut[index].map { it.umfang }, tempoFaktor),
            )
        }
        val beinVorFussball = reihenfolge.indices.any { vorlage.tage[reihenfolge[it]].schwereBeine && vorFussball(tage[it], fussball) }
        return PlanVorschlag(
            vorlage = vorlage,
            empfohlen = true,
            begruendung = begruendung(fussball),
            hinweise = PlanRecommender.hinweise(profil, vorschlagTage) + fussballHinweise(profil, fussball, gewuenscht, einheiten, beinVorFussball),
            tage = vorschlagTage,
        )
    }

    /** Athletik-Block und Lauf immer; Kraftübungen in Prioritätsreihenfolge, solange das Zeitbudget reicht (mindestens zwei). */
    private fun baueTag(tag: VorlageTag, ausruestung: Ausruestung, budgetSekunden: Int, tempoFaktor: Double): List<VorschlagUebung> {
        var uebungen = listOf<VorschlagUebung>()
        for (rolle in tag.rollen) {
            val name = rolle.varianten(ausruestung).firstOrNull { kandidat -> uebungen.none { it.name == kandidat } } ?: continue
            val v = vorgabe(rolle, name)
            val kandidat = VorschlagUebung(name, rolle, v.saetze, v.wiederholungen, v.pausenSekunden, v.aufbauSekunden, v.satzSekunden, v.zeitbasiert)
            val mehr = uebungen + kandidat
            val passt = DauerSchaetzer.sekunden(mehr.map { it.umfang }, tempoFaktor) <= budgetSekunden
            if (rolle in PFLICHT || passt || uebungen.count { it.rolle !in PFLICHT } < MIN_KRAFTUEBUNGEN) uebungen = mehr
        }
        return uebungen
    }

    private fun vorFussball(tag: Weekday, fussball: Set<Weekday>) = Weekday.entries[(tag.ordinal + 1) % Weekday.entries.size] in fussball

    /**
     * Wählt für jede Einheit (in Wochenreihenfolge) einen Tag: nie ein Fußballtag, schwere Beineinheiten nie am
     * Tag davor, Wunschtage bevorzugt, möglichst keine Einheiten an aufeinanderfolgenden Tagen und der Lauf
     * nicht vor dem Fußball. Probiert alle Tagesmengen durch (höchstens 35) und nimmt die mit den geringsten Kosten.
     */
    internal fun verteileWochentage(einheiten: List<VorlageTag>, bevorzugt: Set<Weekday>, fussball: Set<Weekday>): List<Weekday> {
        val alle = Weekday.entries
        // Leichte Einheiten nehmen die Tage vor dem Fußball zuerst, der Lauf zuletzt.
        val leicht = einheiten.indices.filterNot { einheiten[it].schwereBeine }.sortedBy { einheiten[it].istLauf }
        val schwer = einheiten.indices.filter { einheiten[it].schwereBeine }
        var beste: List<Weekday>? = null
        var besteKosten = Int.MAX_VALUE
        for (maske in 0 until (1 shl alle.size)) {
            val tage = alle.filter { ((maske shr it.ordinal) and 1) == 1 }
            if (tage.size != einheiten.size || tage.any { it in fussball }) continue
            val unsicher = ArrayDeque(tage.filter { vorFussball(it, fussball) })
            val zuordnung = arrayOfNulls<Weekday>(einheiten.size)
            leicht.forEach { if (unsicher.isNotEmpty()) zuordnung[it] = unsicher.removeFirst() }
            val uebrig = ArrayDeque(tage.filterNot { vorFussball(it, fussball) } + unsicher)
            (schwer + leicht).filter { zuordnung[it] == null }.forEach { zuordnung[it] = uebrig.removeFirst() }
            val verstoss = einheiten.indices.count { einheiten[it].schwereBeine && vorFussball(zuordnung[it]!!, fussball) }
            val laufVorFussball = einheiten.indices.count { einheiten[it].istLauf && vorFussball(zuordnung[it]!!, fussball) }
            val wunschfremd = if (bevorzugt.isEmpty()) 0 else tage.count { it !in bevorzugt }
            val nachbarn = tage.count { alle[(it.ordinal + 1) % alle.size] in tage }
            val kosten = 100 * verstoss + 10 * wunschfremd + 2 * laufVorFussball + nachbarn
            if (kosten < besteKosten) {
                besteKosten = kosten
                beste = zuordnung.map { it!! }
            }
        }
        return beste ?: alle.take(einheiten.size)
    }

    private fun begruendung(fussball: Set<Weekday>): String {
        val tage = if (fussball.isEmpty()) {
            tr("Ohne Sporttage im Profil verteilt die App die Einheiten gleichmäßig.", "Without sport days in the profile the app spreads the workouts evenly.")
        } else {
            tr("Kraft und Lauf liegen nicht auf deinen Sporttagen (${fussball.sortedBy { it.ordinal }.joinToString { it.kurzform }}), ", "Strength and running are not on your sport days (${fussball.sortedBy { it.ordinal }.joinToString { it.kurzform }}), ") +
                tr("schwere Beineinheiten nie am Tag davor.", "heavy leg workouts never on the day before.")
        }
        return tr("$tage Jede Krafteinheit beginnt mit einem Athletik-Block (Sprünge und Sprints, kurze Serien, volle Pausen), ", "$tage Every strength workout starts with an athletic block (jumps and sprints, short sets, full rest) ") +
            tr("solange du frisch bist — das trainiert Schnelligkeit und Explosivität. Danach 3 Sätze je Übung: moderates Volumen für ", "while you are fresh, which trains speed and explosiveness. Then 3 sets per exercise: moderate volume for ") +
            tr("Muskeln und Definition, ohne die Beine für deinen Sport zu ermüden. Dazu eine Lauf- und Intervall-Einheit pro Woche für die Ausdauer.", "muscle and definition without tiring your legs for your sport. Plus one running and interval workout per week for endurance.")
    }

    private fun fussballHinweise(profil: TrainingProfile, fussball: Set<Weekday>, gewuenscht: Int, einheiten: Int, beinVorFussball: Boolean) = buildList {
        if (profil.fussballTage.isEmpty()) {
            add(tr("Trage im Trainingsprofil deine Sporttage ein, dann plant die App Kraft und Lauf um sie herum.", "Enter your sport days in the training profile and the app plans strength and running around them."))
        }
        if (einheiten < gewuenscht) {
            add(tr("Der Plan hat $einheiten statt $gewuenscht Einheiten: Neben deinem Sport bleibt dafür keine sinnvolle Erholung.", "The plan has $einheiten instead of $gewuenscht workouts: alongside your sport there is not enough recovery time for more."))
        }
        if (einheiten == 2) {
            add(tr("Mit zwei Einheiten bleibt eine Krafteinheit — ab drei Einheiten kommt eine zweite dazu.", "With two workouts there is one strength workout. From three on, a second one is added."))
        }
        if (beinVorFussball && fussball.isNotEmpty()) {
            add(tr("Schwere Beineinheiten ließen sich nicht überall vom Tag vor deinem Sport fernhalten.", "Heavy leg workouts could not always be kept away from the day before your sport."))
        }
        add(tr("Du brauchst eine stabile Box, ein Springseil und etwa 30 m freie Strecke für die Sprints.", "You need a stable box, a skipping rope and about 30 m of free space for the sprints."))
    }
}
