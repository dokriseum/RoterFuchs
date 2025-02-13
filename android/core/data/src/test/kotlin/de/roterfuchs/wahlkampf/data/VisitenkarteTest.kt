package de.roterfuchs.wahlkampf.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitenkarteTest {

    private val helga = Visitenkarte(
        "Helga Meier",
        mapOf(
            Feld.FUNKTION to "Vorsitz",
            Feld.GLIEDERUNG to "Abt. Friedrichsfelde/Rummelsburg",
            Feld.EMAIL to "helga.meier@beispiel.de",
            Feld.TELEFON to "0151 2345678",
            Feld.THEMEN to "Bildung, Mieten",
        ),
    )

    @Test
    fun `nur freigegebene Felder`() {
        val v = vcard(helga)
        assertTrue(v.startsWith("BEGIN:VCARD\r\nVERSION:4.0\r\n"))
        assertTrue("N:Meier;Helga;;;" in v)
        assertTrue("TITLE:Vorsitz" in v)
        assertFalse("TEL" in v)
        assertTrue(v.endsWith("END:VCARD\r\n"))
    }

    @Test
    fun `Komma wird maskiert`() {
        assertTrue("NOTE:Themen: Bildung\\, Mieten" in vcard(helga))
    }

    @Test
    fun telefon() {
        val v = vcard(helga.copy(frei = helga.frei + Feld.TELEFON))
        assertEquals("TEL;VALUE=uri;TYPE=cell:tel:01512345678", v.lines().first { it.startsWith("TEL") }.trim())
    }
}
