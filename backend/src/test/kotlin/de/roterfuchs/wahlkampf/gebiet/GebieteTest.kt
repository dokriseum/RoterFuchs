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

    @Test
    fun `Differenz findet verschobene Grenze`() {
        val alt = datei()
        alt["features"].forEach { (it["properties"] as ObjectNode).put("schluessel", "T2-" + it["properties"]["schluessel"].asText()) }
        gebiete.importieren(alt, GebietsArt.STIMMBEZIRK, LocalDate.of(2021, 9, 1), null)

        val neu = alt.deepCopy<ObjectNode>()
        // 1104 wird nach Osten größer
        val ring = neu["features"][0]["geometry"]["coordinates"][0]
        (ring[1] as com.fasterxml.jackson.databind.node.ArrayNode).set(0, mapper.nodeFactory.numberNode(13.512))
        (ring[2] as com.fasterxml.jackson.databind.node.ArrayNode).set(0, mapper.nodeFactory.numberNode(13.512))
        gebiete.importieren(neu, GebietsArt.STIMMBEZIRK, LocalDate.of(2025, 1, 1), null)

        val d = gebiete.differenz(GebietsArt.STIMMBEZIRK, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 2))
            .filter { it.schluessel.startsWith("T2-") }
            .associateBy { it.schluessel }
        assertEquals(Aenderung.GEAENDERT, d["T2-1104"]!!.aenderung)
        assertEquals(Aenderung.GLEICH, d["T2-1105"]!!.aenderung)
    }

    @Test
    fun `Verschneidung mit Abteilungen`() {
        val abt = mapper.readTree(
            """{"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"Abt. West"},"geometry":{"type":"Polygon","coordinates":[[[13.40,52.50],[13.505,52.50],[13.505,52.52],[13.40,52.52],[13.40,52.50]]]}},
              {"type":"Feature","properties":{"name":"Abt. Ost"},"geometry":{"type":"Polygon","coordinates":[[[13.505,52.50],[13.60,52.50],[13.60,52.52],[13.505,52.52],[13.505,52.50]]]}}
            ]}""",
        )
        gebiete.importieren(abt, GebietsArt.ABTEILUNG, LocalDate.of(2024, 1, 1), null)
        val sb = datei()
        (sb["features"][0]["properties"] as ObjectNode).put("schluessel", "T3-1104")
        (sb as ObjectNode).set<ObjectNode>("features", mapper.createArrayNode().add(sb["features"][0]))
        gebiete.importieren(sb, GebietsArt.ROUTE, LocalDate.of(2024, 1, 1), null)
        val route = gebiete.gueltig(GebietsArt.ROUTE).single { it.schluessel == "T3-1104" }

        val v = gebiete.verschneidung(route.id, GebietsArt.ABTEILUNG).filter { it.name.startsWith("Abt. ") && it.name.length < 10 }

        assertEquals(listOf("Abt. West", "Abt. Ost"), v.map { it.name }.sorted().reversed())
        assertEquals(0.5, v[0].anteil, 0.02)
    }
}
