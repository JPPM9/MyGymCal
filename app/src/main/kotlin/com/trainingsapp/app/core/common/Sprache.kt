package com.trainingsapp.app.core.common

import android.content.Context
import java.util.Locale

/** Sprache der App; die Auswahl steht in den Einstellungen, Standard ist Deutsch. */
enum class Sprache(val anzeigename: String, val gebiet: Locale) {
    DEUTSCH("Deutsch", Locale.GERMANY),
    ENGLISCH("English", Locale.UK),
    ;

    companion object {
        /** Steht fest, solange der Prozess läuft: Enum-Werte und Konstanten übernehmen sie nur einmal. */
        var aktuell: Sprache = DEUTSCH
            internal set

        /** Für Zahlen und Datumsangaben. */
        val locale: Locale get() = aktuell.gebiet

        /** Muss vor allen anderen App-Klassen laufen. SharedPreferences, weil DataStore nicht sofort lesbar ist. */
        fun lade(context: Context) {
            aktuell = entries.firstOrNull { it.name == speicher(context).getString(SCHLUESSEL, null) } ?: DEUTSCH
            Locale.setDefault(aktuell.gebiet)
        }

        /** Schreibt sofort auf die Platte, denn danach startet der Prozess neu. */
        fun speichere(context: Context, sprache: Sprache): Boolean =
            speicher(context).edit().putString(SCHLUESSEL, sprache.name).commit()

        private fun speicher(context: Context) = context.getSharedPreferences("sprache", Context.MODE_PRIVATE)

        private const val SCHLUESSEL = "sprache"
    }
}

/** Text in der eingestellten Sprache. */
fun tr(deutsch: String, englisch: String): String = if (Sprache.aktuell == Sprache.DEUTSCH) deutsch else englisch
