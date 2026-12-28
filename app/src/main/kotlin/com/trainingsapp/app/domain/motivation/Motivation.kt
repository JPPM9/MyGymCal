package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.data.model.Wochenserie
import com.trainingsapp.app.data.model.wochenserie
import com.trainingsapp.app.domain.records.SessionRecords
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** Alles für Startseite und Fortschritts-Screen, aus der Historie berechnet. */
data class Motivation(
    val fortschritt: Fortschritt,
    val tagesziel: Tagesziel,
    val challenges: List<Challenge>,
    /** XP der laufenden Woche inklusive erledigter Herausforderungen. */
    val wochenXp: Int,
    val liga: Liga,
    val duell: WochenDuell,
    /** Übungen der letzten Einheit gegen ihren Stand vor 4 Wochen. */
    val uebungsDuelle: List<UebungsDuell>,
    val serie: Wochenserie,
) {
    val challengesErledigt: Int get() = challenges.count { it.erledigt }
}

/** XP-Gewinn, Level-Stand vor/nach dem Abschluss und aktueller Ligastand (inklusive Tagesziel- und Challenge-XP). */
data class AbschlussStand(
    val xpGewonnen: Int,
    val vorher: Fortschritt,
    val nachher: Fortschritt,
    val liga: Liga,
) {
    val istLevelUp: Boolean get() = nachher.level > vorher.level
}

object MotivationRechner {

    /**
     * Nur abgeschlossene [sessions] und deren [sets]. Herausforderungen und Tagesziele der laufenden Woche zählen nach
     * den aktuellen Plänen und dem aktuellen Profil, vergangene Wochen nach ihrer gespeicherten Regel aus
     * [wochenregeln] (Schlüssel ist der Montag).
     */
    fun berechne(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        aktivitaeten: List<Aktivitaet>,
        plaene: List<TrainingPlan>,
        profil: TrainingProfile?,
        heute: LocalDate = LocalDate.now(),
        wochenregeln: Map<LocalDate, Wochenregel> = emptyMap(),
    ): Motivation {
        val zone = ZoneId.systemDefault()
        val datumJeSession = sessions.associate { it.id to it.startZeit.atZone(zone).toLocalDate() }
        val saetzeJeSession = sets.groupBy { it.sessionId }
        val rekordeJeSession = SessionRecords.anzahlJeSession(sets)
        val einheitenTage = datumJeSession.values.toSet()
        val aktivMinutenJeTag = aktivitaeten.groupBy { it.datum }.mapValues { (_, liste) -> liste.sumOf { it.minuten } }
        val dieseWoche = heute.with(DayOfWeek.MONDAY)
        val aktuelleRegel = Wochenregel.aus(plaene, profil)
        // Ohne gespeicherten Stand gelten Standardregeln: spätere Plan- oder Zielwechsel ändern vergangene XP nie.
        fun regel(montag: LocalDate) = if (montag < dieseWoche) wochenregeln.gueltigIn(montag) else aktuelleRegel

        // XP je Tag aus Einheiten, Aktivitäten und Tageszielen; die Challenge-Prämie kommt wochenweise dazu.
        val xpJeTag = mutableMapOf<LocalDate, Int>()
        sessions.forEach { s ->
            val arbeitssaetze = saetzeJeSession[s.id].orEmpty().count { it.satzTyp.zaehltFuerVolumen }
            xpJeTag.merge(datumJeSession.getValue(s.id), Xp.einheit(arbeitssaetze, rekordeJeSession[s.id] ?: 0), Int::plus)
        }
        aktivMinutenJeTag.forEach { (tag, minuten) -> xpJeTag.merge(tag, Xp.aktivitaet(minuten), Int::plus) }

        val erster = (einheitenTage + aktivMinutenJeTag.keys).minOrNull()
        if (erster != null) {
            generateSequence(erster) { it.plusDays(1) }.takeWhile { !it.isAfter(heute) }.forEach { tag ->
                if (TageszielRechner.berechne(tag, regel(tag.with(DayOfWeek.MONDAY)), tag in einheitenTage, aktivMinutenJeTag[tag] ?: 0).erreicht) {
                    xpJeTag.merge(tag, Xp.JE_TAGESZIEL, Int::plus)
                }
            }
        }

        val sessionsJeWoche = sessions.groupBy { datumJeSession.getValue(it.id).with(DayOfWeek.MONDAY) }
        val aktivitaetenJeWoche = aktivitaeten.groupBy { it.datum.with(DayOfWeek.MONDAY) }
        fun stand(woche: LocalDate): WochenStand {
            val einheiten = sessionsJeWoche[woche].orEmpty()
            val aktiv = aktivitaetenJeWoche[woche].orEmpty()
            return WochenStand(
                start = woche,
                einheiten = einheiten.size,
                volumenKg = einheiten.sumOf { saetzeJeSession[it.id].orEmpty().totalVolume() },
                rekorde = einheiten.sumOf { rekordeJeSession[it.id] ?: 0 },
                aktivMinuten = aktiv.sumOf { it.minuten },
                ausdauerEinheiten = aktiv.count { it.sportart in ChallengeRechner.AUSDAUER_SPORT },
            )
        }
        fun challenges(woche: LocalDate): List<Challenge> = ChallengeRechner.fuer(
            woche = stand(woche),
            vorwoche = stand(woche.minusWeeks(1)),
            wochenziel = regel(woche).wochenziel,
            ziel = regel(woche).ziel,
        )

        val ersteWoche = erster?.with(DayOfWeek.MONDAY) ?: dieseWoche
        val xpJeWoche = xpJeTag.entries.groupBy { it.key.with(DayOfWeek.MONDAY) }.mapValues { (_, e) -> e.sumOf { it.value } }.toMutableMap()
        var aktuelleChallenges = emptyList<Challenge>()
        generateSequence(ersteWoche) { it.plusWeeks(1) }.takeWhile { !it.isAfter(dieseWoche) }.forEach { woche ->
            val liste = challenges(woche)
            xpJeWoche.merge(woche, liste.count { it.erledigt } * Xp.JE_CHALLENGE, Int::plus)
            if (woche == dieseWoche) aktuelleChallenges = liste
        }

        val wochenXp = xpJeWoche[dieseWoche] ?: 0
        val liga = Rivalen.ligaAusHistorie(
            xpJeWoche = xpJeWoche,
            ersteWoche = ersteWoche,
            dieseWoche = dieseWoche,
            heute = heute,
            hatHistorie = erster != null,
        )

        fun summe(von: LocalDate, bis: LocalDate) = xpJeTag.filterKeys { it >= von && it <= bis }.values.sum()
        val damals = Duell.VERGLEICH_TAGE
        val duell = WochenDuell(
            jetztXp = summe(dieseWoche, heute),
            damalsXp = summe(dieseWoche.minusDays(damals), heute.minusDays(damals)),
        )

        return Motivation(
            fortschritt = Xp.fortschritt(xpJeWoche.values.sum()),
            tagesziel = TageszielRechner.berechne(heute, plaene, profil, heute in einheitenTage, aktivMinutenJeTag[heute] ?: 0),
            challenges = aktuelleChallenges,
            wochenXp = wochenXp,
            liga = liga,
            duell = duell,
            uebungsDuelle = sessions.maxByOrNull { it.startZeit }?.let { Duell.uebungen(sets, it.id) }.orEmpty(),
            serie = wochenserie(datumJeSession.values, aktuelleRegel.wochenziel, heute),
        )
    }

    /** Berechnet XP-Zuwachs (Einheit + Tagesziel + neu erledigte Herausforderungen), Level vor/nachher und Ligastand. */
    fun abschluss(
        abgeschlosseneSessions: List<WorkoutSession>,
        abgeschlosseneSets: List<SetEntry>,
        aktuelleSession: WorkoutSession,
        aktuelleSets: List<SetEntry>,
        aktivitaeten: List<Aktivitaet>,
        plaene: List<TrainingPlan>,
        profil: TrainingProfile?,
        heute: LocalDate = LocalDate.now(),
        wochenregeln: Map<LocalDate, Wochenregel> = emptyMap(),
    ): AbschlussStand {
        val sessionTag = aktuelleSession.startZeit.atZone(ZoneId.systemDefault()).toLocalDate()
        val stichtag = maxOf(heute, sessionTag)
        val ohne = abgeschlosseneSessions.filter { it.id != aktuelleSession.id }
        val saetzeOhne = abgeschlosseneSets.filter { it.sessionId != aktuelleSession.id }
        val vorher = berechne(ohne, saetzeOhne, aktivitaeten, plaene, profil, stichtag, wochenregeln).fortschritt
        val nachher = berechne(
            ohne + aktuelleSession.copy(istAbgeschlossen = true),
            saetzeOhne + aktuelleSets,
            aktivitaeten,
            plaene,
            profil,
            stichtag,
            wochenregeln,
        )
        return AbschlussStand(
            xpGewonnen = (nachher.fortschritt.xp - vorher.xp).coerceAtLeast(0),
            vorher = vorher,
            nachher = nachher.fortschritt,
            liga = nachher.liga,
        )
    }
}
