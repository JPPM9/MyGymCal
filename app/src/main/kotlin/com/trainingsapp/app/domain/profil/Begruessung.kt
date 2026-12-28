package com.trainingsapp.app.domain.profil

import com.trainingsapp.app.core.common.tr

/** Gruß zur Tageszeit, mit Vornamen, wenn ein Name im Profil steht. */
fun begruessung(stunde: Int, name: String): String {
    val gruss = when (stunde) {
        in 5..10 -> tr("Guten Morgen", "Good morning")
        in 11..17 -> tr("Hallo", "Hello")
        in 18..22 -> tr("Guten Abend", "Good evening")
        else -> tr("Noch wach", "Still awake")
    }
    return if (name.isBlank()) gruss else "$gruss, ${name.trim().substringBefore(' ')}"
}

/** Anfangsbuchstaben des ersten und letzten Wortes, höchstens zwei. */
fun initialen(name: String): String {
    val worte = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return listOfNotNull(worte.firstOrNull(), worte.drop(1).lastOrNull())
        .joinToString("") { wort -> String(Character.toChars(wort.codePointAt(0))).uppercase() }
}
