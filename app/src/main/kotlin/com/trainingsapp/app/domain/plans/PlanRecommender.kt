package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday

data class VorschlagUebung(
    /** Name aus dem Standard-Katalog — beim Übernehmen wird die Übung gesucht bzw. angelegt. */
    val name: String,
    val rolle: UebungsRolle,
    val saetze: Int,
    val wiederholungen: String,
    val pausenSekunden: Int,
    val aufbauSekunden: Int = DauerSchaetzer.UEBUNG_SEKUNDEN,
    val satzSekunden: Int = DauerSchaetzer.SATZ_SEKUNDEN,
    /** Halteübung oder Lauf: [wiederholungen] sind Sekunden. */
    val zeitbasiert: Boolean = false,
) {
    val umfang: UebungsUmfang get() = UebungsUmfang(saetze, pausenSekunden, aufbauSekunden, satzSekunden)
}

data class VorschlagTag(
    val name: String,
    val wochentage: List<Weekday>,
    val uebungen: List<VorschlagUebung>,
    /** Geschätzte Dauer im eigenen Tempo, gemessen wie der Trainings-Timer. */
    val geschaetzteMinuten: Int,
)

data class PlanVorschlag(
    val vorlage: PlanVorlage,
    val empfohlen: Boolean,
    val begruendung: String,
    val hinweise: List<String>,
    val tage: List<VorschlagTag>,
)

/**
 * Regelbasierte Planvorschläge aus dem Trainingsprofil. Häufigkeit bestimmt die Aufteilung,
 * das Ziel das Satzschema, die Ausrüstung die Übungsvarianten — und die Zeit pro Einheit ist ein
 * echtes Budget: Übungen und Sätze werden nur so weit gefüllt, wie die geschätzte Dauer
 * (im eigenen [Tempo]) hineinpasst.
 */
object PlanRecommender {

    /** Mehr Sätze pro Übung bringen selten mehr und kosten viel Zeit. */
    const val MAX_SAETZE = 4
    private const val MIN_UEBUNGEN = 3
    private const val MAX_UEBUNGEN_EINSTEIGER = 5

    fun vorschlaege(profil: TrainingProfile, tempo: Tempo = TrainingsTempo.RICHTWERT): List<PlanVorschlag> {
        if (!profil.istVollstaendig) return emptyList()
        if (profil.ziel == TrainingsZiel.FUSSBALL_ATHLETIK) return listOf(FussballPlan.vorschlag(profil, tempo.faktor))
        return reihenfolge(profil).mapIndexed { index, vorlage ->
            val tage = baueTage(vorlage, profil, tempo.faktor)
            PlanVorschlag(
                vorlage = vorlage,
                empfohlen = index == 0,
                begruendung = begruendung(vorlage),
                hinweise = hinweise(profil, tage),
                tage = tage,
            )
        }
    }

    internal fun reihenfolge(profil: TrainingProfile): List<PlanVorlage> {
        val einheiten = (profil.einheitenProWoche ?: 3).coerceIn(TrainingProfile.EINHEITEN_OPTIONEN)
        return when (einheiten) {
            2 -> listOf(PlanTemplates.GANZKOERPER_AB, PlanTemplates.OK_UK_2)
            3 -> if (profil.erfahrung == Trainingserfahrung.ERFAHREN) {
                listOf(PlanTemplates.OK_UK_GK, PlanTemplates.GANZKOERPER_ABC)
            } else {
                listOf(PlanTemplates.GANZKOERPER_ABC, PlanTemplates.OK_UK_GK)
            }
            4 -> listOf(PlanTemplates.OK_UK_4, PlanTemplates.PPL_GK)
            5 -> listOf(PlanTemplates.OK_UK_PPL)
            else -> listOf(PlanTemplates.PPL_2)
        }
    }

    private data class Vorgabe(val minSaetze: Int, val maxSaetze: Int, val wiederholungen: String, val pausenSekunden: Int)

    private data class Schema(val grund: Vorgabe, val ergaenzung: Vorgabe) {
        fun fuer(rolle: UebungsRolle) = if (rolle.grunduebung) grund else ergaenzung
    }

    private fun schema(profil: TrainingProfile): Schema {
        val grundMax = if (profil.erfahrung == Trainingserfahrung.EINSTEIGER) 3 else MAX_SAETZE
        return when (profil.ziel) {
            TrainingsZiel.KRAFT -> Schema(Vorgabe(3, grundMax, "4–6", 180), Vorgabe(2, 3, "8–10", 90))
            // Fußball-Athletik hat mit [FussballPlan] ein eigenes Schema und kommt hier nicht an.
            TrainingsZiel.MUSKELAUFBAU, TrainingsZiel.FUSSBALL_ATHLETIK -> Schema(Vorgabe(3, grundMax, "6–10", 90), Vorgabe(2, 3, "10–12", 90))
            TrainingsZiel.FITNESS, TrainingsZiel.ABNEHMEN, null -> Schema(Vorgabe(2, 3, "10–12", 60), Vorgabe(2, 3, "12–15", 60))
        }
    }

    /**
     * Füllt jeden Tag in drei Schritten bis zum Zeitbudget:
     * 1. Übungen in der Prioritätsreihenfolge der Vorlage mit Mindestsätzen (mindestens drei Übungen);
     *    bevor Ergänzungsübungen anderer Muskelgruppen dazukommen, bekommt der Fokus seine Zusatzsätze,
     * 2. fehlende Fokus-Muskelgruppen als Zusatzübung — passt sie nicht, ersetzt sie eine Ergänzungsübung,
     * 3. Zusatzsätze reihum, Fokus und Grundübungen zuerst, bis [MAX_SAETZE] bzw. Budget erreicht.
     */
    internal fun baueTage(vorlage: PlanVorlage, profil: TrainingProfile, tempoFaktor: Double = 1.0): List<VorschlagTag> {
        val ausruestung = profil.ausruestung ?: Ausruestung.STUDIO
        val schema = schema(profil)
        val budgetSekunden = (profil.minutenProEinheit ?: 60) * 60
        val maxUebungen = if (profil.erfahrung == Trainingserfahrung.EINSTEIGER) MAX_UEBUNGEN_EINSTEIGER else Int.MAX_VALUE

        fun dauer(uebungen: List<VorschlagUebung>) = DauerSchaetzer.sekunden(uebungen.map { it.umfang }, tempoFaktor)
        fun passt(uebungen: List<VorschlagUebung>) = dauer(uebungen) <= budgetSekunden
        fun neu(rolle: UebungsRolle, name: String): VorschlagUebung {
            val vorgabe = schema.fuer(rolle)
            return VorschlagUebung(name, rolle, vorgabe.minSaetze, vorgabe.wiederholungen, vorgabe.pausenSekunden)
        }
        fun zusatzFuer(gruppe: MuscleGroup, vorhanden: List<VorschlagUebung>): VorschlagUebung? =
            UebungsRolle.entries
                .filter { it.muskelgruppe == gruppe && !it.fussball }
                .firstNotNullOfOrNull { rolle ->
                    rolle.varianten(ausruestung).firstOrNull { kandidat -> vorhanden.none { it.name == kandidat } }
                        ?.let { neu(rolle, it) }
                }

        val maxSaetze = { rolle: UebungsRolle -> schema.fuer(rolle).maxSaetze }
        val gebaut = vorlage.tage.map { tag ->
            var uebungen = listOf<VorschlagUebung>()
            var fokusSaetzeVergeben = profil.fokus.isEmpty()
            for (rolle in tag.rollen) {
                if (uebungen.size >= maxUebungen) break
                val name = rolle.varianten(ausruestung).firstOrNull { kandidat -> uebungen.none { it.name == kandidat } }
                    ?: continue
                if (!fokusSaetzeVergeben && !rolle.grunduebung && rolle.muskelgruppe !in profil.fokus) {
                    uebungen = verteileZusatzsaetze(uebungen, profil.fokus, ::passt, maxSaetze) { it.rolle.muskelgruppe in profil.fokus }
                    fokusSaetzeVergeben = true
                }
                val kandidat = neu(rolle, name)
                if (uebungen.size < MIN_UEBUNGEN || passt(uebungen + kandidat)) uebungen = uebungen + kandidat
            }
            tag to uebungen
        }.toMutableList()

        profil.fokus.sortedBy { it.ordinal }.forEach { gruppe ->
            if (gebaut.any { (_, uebungen) -> uebungen.any { it.rolle.muskelgruppe == gruppe } }) return@forEach
            val nachRestzeit = gebaut.indices.sortedBy { dauer(gebaut[it].second) }
            val ergaenzt = nachRestzeit.firstNotNullOfOrNull { index ->
                val (_, uebungen) = gebaut[index]
                zusatzFuer(gruppe, uebungen)?.let { uebungen + it }?.takeIf(::passt)?.let { index to it }
            } ?: nachRestzeit.firstNotNullOfOrNull { index ->
                val (_, uebungen) = gebaut[index]
                val ersetzbar = uebungen.indexOfLast { !it.rolle.grunduebung && it.rolle.muskelgruppe !in profil.fokus }
                if (ersetzbar < 0) return@firstNotNullOfOrNull null
                val zusatz = zusatzFuer(gruppe, uebungen) ?: return@firstNotNullOfOrNull null
                uebungen.toMutableList().apply { removeAt(ersetzbar); add(zusatz) }.takeIf(::passt)?.let { index to it }
            } ?: return@forEach
            gebaut[ergaenzt.first] = gebaut[ergaenzt.first].first to ergaenzt.second
        }

        val reihenfolge = einheitenReihenfolge(vorlage)
        val wochentage = verteileWochentage(reihenfolge.size, profil.bevorzugteTage)
        return gebaut.mapIndexed { tagIndex, (tag, basis) ->
            val uebungen = verteileZusatzsaetze(basis, profil.fokus, ::passt, maxSaetze)
            VorschlagTag(
                name = tag.name,
                wochentage = reihenfolge.indices.filter { reihenfolge[it] == tagIndex }.map { wochentage[it] },
                uebungen = uebungen,
                geschaetzteMinuten = DauerSchaetzer.minuten(uebungen.map { it.umfang }, tempoFaktor),
            )
        }
    }

    /** Reihum je ein Satz mehr, solange das Budget reicht — so wachsen alle Übungen gleichmäßig. */
    private fun verteileZusatzsaetze(
        basis: List<VorschlagUebung>,
        fokus: Set<MuscleGroup>,
        passt: (List<VorschlagUebung>) -> Boolean,
        maxSaetze: (UebungsRolle) -> Int,
        nurFuer: (VorschlagUebung) -> Boolean = { true },
    ): List<VorschlagUebung> {
        var uebungen = basis
        val prioritaet = basis.indices.filter { nurFuer(basis[it]) }.sortedWith(
            compareBy<Int>({ basis[it].rolle.muskelgruppe !in fokus }, { !basis[it].rolle.grunduebung }, { it }),
        )
        var geaendert = true
        while (geaendert) {
            geaendert = false
            for (index in prioritaet) {
                val uebung = uebungen[index]
                if (uebung.saetze >= maxSaetze(uebung.rolle)) continue
                val versuch = uebungen.toMutableList().also { it[index] = uebung.copy(saetze = uebung.saetze + 1) }
                if (passt(versuch)) {
                    uebungen = versuch
                    geaendert = true
                }
            }
        }
        return uebungen
    }

    /** Reihenfolge der Einheiten in der Woche, z. B. O, U, O, U statt O, O, U, U. */
    internal fun einheitenReihenfolge(vorlage: PlanVorlage): List<Int> {
        val maxRunden = vorlage.tage.maxOf { it.proWoche }
        return (0 until maxRunden).flatMap { runde ->
            vorlage.tage.indices.filter { vorlage.tage[it].proWoche > runde }
        }
    }

    private val STANDARD_TAGE = mapOf(
        1 to listOf(Weekday.MONTAG),
        2 to listOf(Weekday.MONTAG, Weekday.DONNERSTAG),
        3 to listOf(Weekday.MONTAG, Weekday.MITTWOCH, Weekday.FREITAG),
        4 to listOf(Weekday.MONTAG, Weekday.DIENSTAG, Weekday.DONNERSTAG, Weekday.FREITAG),
        5 to listOf(Weekday.MONTAG, Weekday.DIENSTAG, Weekday.MITTWOCH, Weekday.FREITAG, Weekday.SAMSTAG),
        6 to listOf(Weekday.MONTAG, Weekday.DIENSTAG, Weekday.MITTWOCH, Weekday.DONNERSTAG, Weekday.FREITAG, Weekday.SAMSTAG),
    )

    /**
     * Wählt [anzahl] Wochentage: aus den bevorzugten möglichst gleichmäßig verteilt; reichen sie
     * nicht, wird mit einem üblichen Muster (z. B. Mo/Mi/Fr) aufgefüllt.
     */
    internal fun verteileWochentage(anzahl: Int, bevorzugt: Set<Weekday>): List<Weekday> {
        val sortiert = bevorzugt.sortedBy { it.ordinal }
        if (sortiert.size >= anzahl) {
            return (0 until anzahl).map { sortiert[it * sortiert.size / anzahl] }
        }
        val auffuellung = (STANDARD_TAGE[anzahl].orEmpty() + Weekday.entries).distinct()
        return (sortiert + auffuellung.filter { it !in sortiert }.take(anzahl - sortiert.size))
            .sortedBy { it.ordinal }
    }

    private fun begruendung(vorlage: PlanVorlage): String = when (vorlage.id) {
        PlanTemplates.GANZKOERPER_AB.id ->
            tr("Jede Muskelgruppe zweimal pro Woche — das Maximum, das zwei Termine hergeben.", "Every muscle group twice a week, the most that two workouts allow.")
        PlanTemplates.OK_UK_2.id ->
            tr("Zwei fokussierte Einheiten; jede Muskelgruppe einmal pro Woche, dafür mit mehr Übungen.", "Two focused workouts; every muscle group once a week, but with more exercises.")
        PlanTemplates.GANZKOERPER_ABC.id ->
            tr("Dreimal Ganzkörper mit wechselnden Übungen: jede Muskelgruppe dreimal pro Woche, viel Übung in den Grundbewegungen.", "Full body three times with changing exercises: every muscle group three times a week, lots of practice in the basic movements.")
        PlanTemplates.OK_UK_GK.id ->
            tr("Zwei fokussierte Tage plus ein Ganzkörpertag: jede Muskelgruppe zweimal pro Woche bei mehr Übungsvielfalt.", "Two focused days plus a full body day: every muscle group twice a week with more variety.")
        PlanTemplates.OK_UK_4.id ->
            tr("Der Klassiker für vier Einheiten: jede Muskelgruppe zweimal pro Woche, kompakte und planbare Einheiten.", "The classic for four workouts: every muscle group twice a week, compact and easy to plan.")
        PlanTemplates.PPL_GK.id ->
            tr("Push, Pull und Beine plus ein Ganzkörpertag: jede Muskelgruppe zweimal pro Woche, mit mehr Abwechslung.", "Push, pull and legs plus a full body day: every muscle group twice a week, with more variety.")
        PlanTemplates.OK_UK_PPL.id ->
            tr("Fünf Einheiten aus zwei bewährten Aufteilungen: jede Muskelgruppe zweimal pro Woche.", "Five workouts from two proven splits: every muscle group twice a week.")
        PlanTemplates.PPL_2.id ->
            tr("Jede Muskelgruppe zweimal pro Woche mit hohem Wochenvolumen — für sechs feste Termine.", "Every muscle group twice a week with high weekly volume, for six fixed workouts.")
        else -> ""
    }

    internal fun hinweise(profil: TrainingProfile, tage: List<VorschlagTag>): List<String> = buildList {
        if (profil.erfahrung == Trainingserfahrung.EINSTEIGER && (profil.einheitenProWoche ?: 0) >= 5) {
            add(tr("Für den Einstieg reichen meist drei bis vier Einheiten pro Woche — mehr Termine sind schwerer durchzuhalten.", "Three to four workouts per week are usually enough to start. More are harder to keep up."))
        }
        val budget = profil.minutenProEinheit ?: 60
        val laengste = tage.maxOfOrNull { it.geschaetzteMinuten } ?: 0
        if (laengste > budget) {
            add(tr("Schon mit drei Übungen dauert eine Einheit bei dir ≈ $laengste Min. — etwas länger als deine $budget Min.", "Even with three exercises a workout takes you ≈ $laengste min, a little longer than your $budget min."))
        } else if (laengste < budget * 3 / 4) {
            add(tr("Die Einheiten dauern ≈ $laengste Min. — kürzer als deine $budget Min., weil der Vorschlag Übungen und Sätze bewusst begrenzt.", "The workouts take ≈ $laengste min, shorter than your $budget min, because the suggestion limits exercises and sets on purpose."))
        }
        if (tage.any { tag -> tag.uebungen.any { it.name == "Klimmzüge" } }) {
            add(tr("Für Klimmzüge brauchst du eine Stange.", "You need a bar for pull-ups."))
        }
        val fehlend = profil.fokus.filter { gruppe -> tage.none { tag -> tag.uebungen.any { it.rolle.muskelgruppe == gruppe } } }
        if (fehlend.isNotEmpty()) {
            add(tr("Für ${fehlend.joinToString { it.anzeigename }} passt mit deiner Zeit und Ausrüstung keine zusätzliche Übung in den Plan.", "With your time and equipment no extra exercise for ${fehlend.joinToString { it.anzeigename }} fits into the plan."))
        }
        if (profil.bevorzugteTage.isNotEmpty() && profil.bevorzugteTage.size < (profil.einheitenProWoche ?: 0)) {
            add(tr("Du hast weniger Wunschtage als Einheiten gewählt — die übrigen Tage sind ergänzt.", "You chose fewer preferred days than workouts. The other days were added."))
        }
    }
}
