package com.trainingsapp.app.domain.nutrition

/** Barcodes vergleichen. Open-Food-Facts-Einträge tragen ihre Nummer in der Katalog-ID („OFF:4337256051019“). */
object Barcode {
    /** Kennung eines eigenen Lebensmittels, das beim Scannen angelegt wurde. */
    const val EIGEN = "EAN:"

    /**
     * Ziffern ohne führende Nullen, damit UPC-A (12 Stellen) und EAN-13 mit Null davor dasselbe sind;
     * null, wenn es kein Warencode ist.
     */
    fun schluessel(code: String): String? =
        code.trim().takeIf { it.length in 8..14 && it.all(Char::isDigit) }?.trimStart('0')?.ifEmpty { null }

    /** Der verkürzte UPC-E (8 Stellen, USA) als voller 12-stelliger Code; alles andere unverändert. */
    fun ausgeschrieben(code: String, format: String?): String {
        if (format != "UPC_E" || code.length != 8 || !code.all(Char::isDigit)) return code
        val d = code.substring(1, 7)
        val mitte = when (d[5]) {
            '0', '1', '2' -> "${d.take(2)}${d[5]}0000${d.substring(2, 5)}"
            '3' -> "${d.take(3)}00000${d.substring(3, 5)}"
            '4' -> "${d.take(4)}00000${d[4]}"
            else -> "${d.take(5)}0000${d[5]}"
        }
        return code.first() + mitte + code.last()
    }

    fun passt(katalogId: String?, schluessel: String): Boolean =
        katalogId != null && (katalogId.startsWith("OFF:") || katalogId.startsWith(EIGEN)) &&
            schluessel(katalogId.substringAfter(':')) == schluessel
}
