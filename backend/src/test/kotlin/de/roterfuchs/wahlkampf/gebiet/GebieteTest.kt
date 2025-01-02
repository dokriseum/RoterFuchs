package de.roterfuchs.wahlkampf.gebiet

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.time.LocalDate
import kotlin.test.assertEquals

@SpringBootTest
@Import(TestDatenbank::class)
class GebieteTest {

    @Autowired
    lateinit var gebiete: Gebiete

    @Autowired
    lateinit var mapper: ObjectMapper

    private fun datei() = mapper.readTree(javaClass.getResource("/stimmbezirke-test.geojson"))

    @Test
    fun `neuer Stand beendet den alten`() {
        val alt = datei()
        // Schlüssel eindeutig machen, die Testdatenbank wird von allen Tests geteilt
        alt["features"].forEach { (it["properties"] as ObjectNode).put("schluessel", "T1-" + it["properties"]["schluessel"].asText()) }
        gebiete.importieren(alt, GebietsArt.STIMMBEZIRK, LocalDate.of(2021, 9, 1), "Wahlamt 2021")

        val neu = alt.deepCopy<ObjectNode>()
        val e = gebiete.importieren(neu, GebietsArt.STIMMBEZIRK, LocalDate.of(2025, 1, 1), "Wahlamt 2025")

        assertEquals(2, e.neu)
        assertEquals(2, e.beendet)
        val damals = gebiete.gueltig(GebietsArt.STIMMBEZIRK, LocalDate.of(2024, 6, 1)).filter { it.schluessel!!.startsWith("T1-") }
        val heute = gebiete.gueltig(GebietsArt.STIMMBEZIRK, LocalDate.of(2025, 2, 1)).filter { it.schluessel!!.startsWith("T1-") }
        assertEquals(2, damals.size)
        assertEquals(2, heute.size)
        assertEquals(LocalDate.of(2024, 12, 31), damals.first().gueltigBis)
    }

    @Test
    fun `Feature ohne Geometrie wird gemeldet`() {
        val kaputt = mapper.readTree("""{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"name":"x"},"geometry":null}]}""")
        val e = gebiete.importieren(kaputt, GebietsArt.ROUTE, LocalDate.now(), null)
        assertEquals(0, e.neu)
        assertEquals(1, e.fehler.size)
    }
}
