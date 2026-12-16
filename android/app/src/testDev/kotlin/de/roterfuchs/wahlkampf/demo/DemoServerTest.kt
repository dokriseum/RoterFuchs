package de.roterfuchs.wahlkampf.demo

import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.Ausgeliehen
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoServerTest {

    private val server = DemoServer()

    private fun get(pfad: String, konto: String?, vararg parameter: Pair<String, String>) =
        server.bearbeiten(Anfrage("GET", ("api/$pfad").split("/"), mapOf(*parameter), null), konto?.let { testkonto(it) })

    @Test
    fun `jedes Testkonto kommt durch me`() {
        for (k in testkonten) {
            val a = get("me", k.kennung)
            assertEquals(200, a.code)
            val ich = json.decodeFromString<Ich>(a.text)
            assertEquals(k.name, ich.name)
            assertEquals(k.rollen.size, ich.rollen.size)
        }
    }

    @Test
    fun `ohne Token nur oeffentlich`() {
        assertEquals(401, get("aktionen", null, "gliederung" to OV).code)
        val liste = json.decodeFromString<List<Aktion>>(get("oeffentlich/aktionen", null, "gliederung" to OV).text)
        assertTrue(liste.isNotEmpty())
        assertTrue(liste.all { it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH })
    }

    @Test
    fun `Unterstuetzer sieht weniger als Mitglied`() {
        val tom = json.decodeFromString<List<Aktion>>(get("aktionen", "tom", "gliederung" to OV).text)
        val mehmet = json.decodeFromString<List<Aktion>>(get("aktionen", "mehmet", "gliederung" to OV).text)
        assertTrue(tom.all { it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH })
        assertTrue(mehmet.size > tom.size)
    }

    @Test
    fun `Anliegen und Warnungen nur fuer Leitung`() {
        assertEquals(403, get("anliegen", "mehmet", "gliederung" to OV).code)
        assertEquals(200, get("anliegen", "helga", "gliederung" to OV).code)
        assertEquals(200, get("anliegen", "jana", "gliederung" to OV).code)
        assertEquals(404, get("orte/warnungen", "mehmet", "gliederung" to OV).code)
        assertEquals(200, get("orte/warnungen", "helga", "gliederung" to OV).code)
    }

    @Test
    fun `Wer bringt was nennt den Gegenstand`() {
        val l = json.decodeFromString<List<Ausgeliehen>>(get("aktionen/a-infostand/material", "helga").text)
        assertEquals(listOf("Klapptisch", "Pavillon 3×3 m, rot"), l.map { it.name }.sorted())
    }

    @Test
    fun `Wahlkreis nur fuer Kandidierende`() {
        assertEquals(403, get("aktionen/wahlkreis", "helga").code)
        assertEquals(200, get("aktionen/wahlkreis", "lea").code)
    }

    @Test
    fun `Warteliste rueckt nach`() {
        val voll = "a-infostand-s1"
        for (k in listOf("tom", "jana", "lea")) {
            server.bearbeiten(Anfrage("POST", "api/aktionen/a-infostand/schichten/$voll/teilnahme".split("/"), emptyMap(), null), testkonto(k))
        }
        fun status(k: String) = json.decodeFromString<Aktion>(get("aktionen/a-infostand", k).text).schichten.first().meinStatus
        assertEquals("ANGEMELDET", status("tom"))
        assertEquals("WARTELISTE", status("jana"))
        server.bearbeiten(Anfrage("DELETE", "api/aktionen/a-infostand/schichten/$voll/teilnahme".split("/"), emptyMap(), null), testkonto("tom"))
        assertEquals("ANGEMELDET", status("jana"))
    }

    @Test
    fun `alles was die App liest antwortet`() {
        val pfade = listOf(
            "me/export", "plakate", "plakate/motive", "plakate/abhaengen", "plakate/uebersicht", "plakate/export.geojson",
            "plakate/plakat-1", "haustuer/kampagnen", "haustuer/kampagnen/kampagne-wohnen/routen", "haustuer/routen/route-3",
            "haustuer/kampagnen/kampagne-wohnen/leitfaden", "material", "aktionen/a-infostand/material", "nachrichten",
            "benachrichtigung/reichweite", "einstellungen/benachrichtigung", "orte", "aktionen/a-gestern/nachbereitung",
            "aktionen/a-infostand/genehmigung", "aktionen/a-infostand/strichliste", "anliegen/anliegen-1", "anliegen/anliegen-1/stellen",
        )
        for (p in pfade) {
            val a = get(p, "helga", "gliederung" to OV, "typ" to "INFOSTAND", "lat" to "52.5", "lon" to "13.49")
            assertEquals("$p: ${a.text}", 200, a.code)
        }
    }

    @Test
    fun `Hausbesuch mit mehreren Tueren`() {
        fun senden(body: String) = server.bearbeiten(
            Anfrage("POST", "api/haustuer/tueren/tuer-3-5/besuch".split("/"), emptyMap(), body), testkonto("helga"),
        )
        assertEquals(400, senden("""{"klingeln":3,"geoeffnet":2,"tueren":[]}""").code)
        val ok = senden("""{"klingeln":5,"geoeffnet":2,"tueren":[{"ergebnis":"GESPRAECH","antworten":{"thema":"Mieten und Wohnen"}},{"ergebnis":"MATERIAL"}]}""")
        assertEquals(201, ok.code)
        val r = json.decodeFromString<de.roterfuchs.wahlkampf.data.Route>(get("haustuer/routen/route-3", "helga").text)
        val haus = r.tueren.first { it.id == "tuer-3-5" }
        assertEquals(5, haus.klingeln)
        assertEquals("2 von 5 offen · 1 Gespräch", haus.stand)
    }
}
