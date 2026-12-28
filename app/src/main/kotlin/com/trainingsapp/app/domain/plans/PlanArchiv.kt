package com.trainingsapp.app.domain.plans

/** „Bisherige Pläne ersetzen“: alte Pläne werden archiviert, nicht gelöscht (Historie bleibt, wiederherstellbar). */
object PlanArchiv {

    /**
     * Welche aktiven Pläne nach dem Speichern archiviert werden: alle außer den eben angelegten oder aktualisierten
     * [neuePlanIds] (der neue Plan bzw. alle Pläne derselben Vorschlags-Übernahme).
     */
    fun zuArchivieren(aktivePlanIds: List<Long>, neuePlanIds: Collection<Long>): List<Long> =
        aktivePlanIds.filterNot { it in neuePlanIds }
}
