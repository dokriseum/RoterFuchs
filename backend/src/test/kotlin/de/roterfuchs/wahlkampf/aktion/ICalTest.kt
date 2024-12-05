package de.roterfuchs.wahlkampf.aktion

import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ICalTest {

    private val aktion = Aktion(
        id = UUID.fromString("a9aea536-015b-421b-8b55-f4fe9c0e6dbc"),
        gliederungId = UUID.randomUUID(),
        typ = AktionsTyp.INFOSTAND,
        titel = "Infostand Nöldnerplatz, am S-Bahnhof",
        ortText = "Nöldnerplatz; Ausgang S-Bahn",
        ort = Ort(52.5036, 13.4855),
        beginn = Instant.parse("2024-12-14T09:00:00Z"),
        ende = Instant.parse("2024-12-14T13:00:00Z"),
        treffpunkt = null,
        personenBenoetigt = null,
        material = null,
        ansprechpersonId = null,
        sichtbarkeit = Sichtbarkeit.OEFFENTLICH,
    )

    @Test
    fun `Termin mit Escaping und CRLF`() {
        val ics = ICal.kalender("Test", listOf(aktion), Instant.parse("2024-12-05T19:00:00Z"))
        assertTrue(ics.contains("SUMMARY:Infostand Nöldnerplatz\\, am S-Bahnhof\r\n"))
        assertTrue(ics.contains("LOCATION:Nöldnerplatz\\; Ausgang S-Bahn\r\n"))
        assertTrue(ics.contains("DTSTART:20241214T090000Z\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun `lange Zeilen werden nach 75 Bytes gefaltet`() {
        val lang = "SUMMARY:" + "ä".repeat(60)
        val gefaltet = ICal.falten(lang)
        gefaltet.split("\r\n").forEach { assertTrue(it.toByteArray().size <= 75, it) }
        assertEquals(lang, gefaltet.replace("\r\n ", ""))
    }
}
