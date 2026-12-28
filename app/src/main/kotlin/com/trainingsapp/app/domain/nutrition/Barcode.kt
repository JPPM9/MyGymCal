package com.trainingsapp.app.domain.nutrition

/** Barcodes vergleichen. Open-Food-Facts-Einträge tragen ihre Nummer in der Katalog-ID („OFF:4337256051019“). */
object Barcode {
    /** Kennung eines eigenen Lebensmittels, das beim Scannen angelegt wurde. */
    const val EIGEN = "EAN:"

    /**
     * Ziffern ohne führende Nullen, damit UPC-A (12 Stellen) und EAN-13 mit Null davor dasselbe sind;
     * null, wenn es kein Warencode ist.
     */
    // shortcut: der verkürzte UPC-E (USA) wird nicht auf UPC-A aufgeweitet; erst nötig, wenn solche Produkte fehlen.
    fun schluessel(code: String): String? =
        code.trim().takeIf { it.length in 8..14 && it.all(Char::isDigit) }?.trimStart('0')?.ifEmpty { null }

    fun passt(katalogId: String?, schluessel: String): Boolean =
        katalogId != null && (katalogId.startsWith("OFF:") || katalogId.startsWith(EIGEN)) &&
            schluessel(katalogId.substringAfter(':')) == schluessel
}
