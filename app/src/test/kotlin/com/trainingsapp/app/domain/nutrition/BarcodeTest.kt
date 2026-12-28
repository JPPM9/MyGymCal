package com.trainingsapp.app.domain.nutrition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeTest {
    @Test fun upcUndEanMitFuehrenderNullSindGleich() {
        assertEquals(Barcode.schluessel("036000291452"), Barcode.schluessel("0036000291452"))
        assertTrue(Barcode.passt("OFF:0036000291452", Barcode.schluessel("036000291452")!!))
        assertTrue(Barcode.passt("EAN:4337256051019", Barcode.schluessel("4337256051019")!!))
    }

    @Test fun upcEWirdAusgeschrieben() {
        assertEquals("042100005264", Barcode.ausgeschrieben("04252614", "UPC_E"))
        assertEquals("012300000451", Barcode.ausgeschrieben("01234531", "UPC_E"))
        assertEquals("012340000058", Barcode.ausgeschrieben("01234548", "UPC_E"))
        assertEquals("012345000058", Barcode.ausgeschrieben("01234558", "UPC_E"))
        assertEquals("04252614", Barcode.ausgeschrieben("04252614", "EAN_8"))
    }

    @Test fun anderesIstKeinBarcode() {
        assertNull(Barcode.schluessel("https://example.org"))
        assertNull(Barcode.schluessel("123"))
        assertNull(Barcode.schluessel("00000000"))
    }

    @Test fun andereKatalogeZaehlenNicht() {
        assertFalse(Barcode.passt("B100000000", "100000000"))
        assertFalse(Barcode.passt(null, "100000000"))
    }
}
