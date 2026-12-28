package com.trainingsapp.app.domain.session

/**
 * Zustand einer Übung in der laufenden Einheit: normal, entfernt, durch eine andere ersetzt oder abgeschlossen.
 * Wird per Ordinal gespeichert (Einstellungen) — neue Werte nur am Ende anhängen.
 */
enum class UebungsStatus { AKTIV, ENTFERNT, ERSETZT, FERTIG }

/**
 * Eine Zeile der Übungsliste einer laufenden Einheit. Sätze hängen an [exerciseId]; deshalb kommt jede Übung höchstens
 * einmal vor, auch als kompakte Zeile (ENTFERNT/ERSETZT), die ihre geloggten Sätze behält.
 */
data class UebungsSlot(
    val exerciseId: Long,
    /** Plan-Übung, aus der Ziel, Pause und Supersatz stammen; null bei hinzugefügten Übungen. */
    val planExerciseId: Long?,
    val status: UebungsStatus = UebungsStatus.AKTIV,
    val ersetztDurch: Long? = null,
)

sealed interface UebungsAenderung {
    data class Geaendert(val liste: List<UebungsSlot>) : UebungsAenderung

    /** Die Übung steht schon in der Einheit (auch entfernt oder ersetzt) — nichts wird geändert. */
    data class SchonVorhanden(val slot: UebungsSlot) : UebungsAenderung
}

/** Reine Listenoperationen für „Übung ändern“ (nur diese Einheit; der Plan bleibt unberührt). */
object UebungsListe {

    /**
     * Tauscht [alt] gegen [neu]. Ohne geloggte Sätze wird die Zeile an Ort und Stelle ersetzt; mit Sätzen bleibt
     * [alt] als ERSETZT-Zeile stehen und [neu] folgt direkt darunter (gleiche Plan-Vorgaben).
     */
    fun tauschen(liste: List<UebungsSlot>, alt: Long, neu: Long, hatSaetze: Boolean): UebungsAenderung {
        liste.firstOrNull { it.exerciseId == neu }?.let { return UebungsAenderung.SchonVorhanden(it) }
        val index = liste.indexOfFirst { it.exerciseId == alt }
        if (index < 0) return UebungsAenderung.Geaendert(liste)
        val slot = liste[index]
        val ersatz = UebungsSlot(neu, slot.planExerciseId)
        val ergebnis = liste.toMutableList()
        if (hatSaetze) {
            ergebnis[index] = slot.copy(status = UebungsStatus.ERSETZT, ersetztDurch = neu)
            ergebnis.add(index + 1, ersatz)
        } else {
            ergebnis[index] = ersatz
        }
        return UebungsAenderung.Geaendert(ergebnis)
    }

    /** Entfernt [id]: ohne Sätze verschwindet die Zeile, mit Sätzen bleibt sie als ENTFERNT stehen. */
    fun entfernen(liste: List<UebungsSlot>, id: Long, hatSaetze: Boolean): List<UebungsSlot> =
        if (hatSaetze) {
            liste.map { if (it.exerciseId == id) it.copy(status = UebungsStatus.ENTFERNT, ersetztDurch = null) else it }
        } else {
            liste.filterNot { it.exerciseId == id }
        }

    /** Fügt [neu] hinter [nach] ein (ohne [nach] ganz vorn). Eine vorhandene Übung wird nicht doppelt angelegt. */
    fun hinzufuegen(liste: List<UebungsSlot>, neu: Long, nach: Long?): UebungsAenderung {
        liste.firstOrNull { it.exerciseId == neu }?.let { return UebungsAenderung.SchonVorhanden(it) }
        val index = liste.indexOfFirst { it.exerciseId == nach }
        return UebungsAenderung.Geaendert(liste.toMutableList().apply { add(index + 1, UebungsSlot(neu, null)) })
    }

    /** Der erste neue Satz einer entfernten oder ersetzten Übung macht sie wieder aktiv; eine abgeschlossene bleibt abgeschlossen. */
    fun aktivieren(liste: List<UebungsSlot>, id: Long): List<UebungsSlot> =
        liste.map { if (it.exerciseId == id && it.status in WIEDER_AKTIVIERBAR) it.copy(status = UebungsStatus.AKTIV, ersetztDurch = null) else it }

    /** „Übung abschließen“ (Knopf oder erreichtes Satzziel): Sätze bleiben, neue nur noch über „+ Satz hinzufügen“. */
    fun abschliessen(liste: List<UebungsSlot>, id: Long): List<UebungsSlot> =
        liste.map { if (it.exerciseId == id) it.copy(status = UebungsStatus.FERTIG, ersetztDurch = null) else it }

    /**
     * Auto-Sperre: Der Arbeitssatz, mit dem das Satzziel erreicht wird, schließt die Übung ab. Nur genau beim Erreichen,
     * damit ein „Rückgängig“ hält und weitere Sätze danach nicht erneut sperren. Aufwärmsätze zählen nicht.
     */
    fun erreichtZiel(zielSaetze: Int?, arbeitssaetzeVorher: Int, neuerSatzZaehlt: Boolean): Boolean =
        zielSaetze != null && neuerSatzZaehlt && arbeitssaetzeVorher + 1 == zielSaetze

    /**
     * Die Übung, die ausgeklappt ist: die gewählte (Antippen einer Zeile), sofern sie aktiv oder abgeschlossen ist,
     * sonst die erste aktive. Null, wenn nichts mehr offen ist.
     */
    fun aktuelleUebung(uebungen: List<Pair<Long, UebungsStatus>>, gewaehlt: Long?): Long? =
        uebungen.firstOrNull { (id, status) -> id == gewaehlt && status in SICHTBAR }?.first
            ?: uebungen.firstOrNull { it.second == UebungsStatus.AKTIV }?.first

    private val SICHTBAR = setOf(UebungsStatus.AKTIV, UebungsStatus.FERTIG)

    private val WIEDER_AKTIVIERBAR = setOf(UebungsStatus.ENTFERNT, UebungsStatus.ERSETZT)

    /** Geloggte Sätze ohne Zeile (z. B. nach einem Neustart ohne gespeicherte Liste) bekommen eine aktive Zeile. */
    fun abgleichen(liste: List<UebungsSlot>, geloggteIds: Collection<Long>): List<UebungsSlot> {
        val fehlend = geloggteIds.distinct().filter { id -> liste.none { it.exerciseId == id } }
        return liste + fehlend.map { UebungsSlot(it, null) }
    }

    /** Plan-Reihenfolge als Startliste; jede Übung höchstens einmal. */
    fun ausPlan(uebungen: List<Pair<Long, Long>>): List<UebungsSlot> =
        uebungen.distinctBy { it.first }.map { (exerciseId, planExerciseId) -> UebungsSlot(exerciseId, planExerciseId) }

    /** Vier Zahlen je Zeile (zum Speichern): Übung, Plan-Übung oder -1, Status, ersetzt durch oder -1. */
    fun kodieren(liste: List<UebungsSlot>): LongArray = liste.flatMap {
        listOf(it.exerciseId, it.planExerciseId ?: -1L, it.status.ordinal.toLong(), it.ersetztDurch ?: -1L)
    }.toLongArray()

    fun dekodieren(daten: LongArray): List<UebungsSlot> = daten.toList().chunked(4).filter { it.size == 4 }.map {
        UebungsSlot(
            exerciseId = it[0],
            planExerciseId = it[1].takeIf { id -> id >= 0 },
            status = UebungsStatus.entries.getOrElse(it[2].toInt()) { UebungsStatus.AKTIV },
            ersetztDurch = it[3].takeIf { id -> id >= 0 },
        )
    }
}
