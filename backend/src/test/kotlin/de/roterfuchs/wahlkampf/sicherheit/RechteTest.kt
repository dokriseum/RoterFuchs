package de.roterfuchs.wahlkampf.sicherheit

import de.roterfuchs.wahlkampf.TestDatenbank
import de.roterfuchs.wahlkampf.aktion.AktionRepository
import de.roterfuchs.wahlkampf.aktion.AktionsTyp
import de.roterfuchs.wahlkampf.aktion.NeueAktion
import de.roterfuchs.wahlkampf.aktion.Sichtbarkeit
import de.roterfuchs.wahlkampf.anliegen.AnliegenService
import de.roterfuchs.wahlkampf.anliegen.NeuesAnliegen
import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Die Lücken aus dem ersten Stand, jede einmal von außen angefragt */
@SpringBootTest(properties = ["wahlkampf.drossel.anmeldung=5"])
@AutoConfigureMockMvc
@Import(TestDatenbank::class)
class RechteTest {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var jdbc: JdbcClient
    @Autowired lateinit var konten: Konten
    @Autowired lateinit var aktionen: AktionRepository
    @Autowired lateinit var anliegen: AnliegenService

    private val kreis = UUID.randomUUID()
    private val hier = UUID.randomUUID()
    private val dort = UUID.randomUUID()
    private val mitglied = UUID.randomUUID()
    private val koordination = UUID.randomUUID()
    private val unterstuetzer = UUID.randomUUID()
    private val fremd = UUID.randomUUID()

    private fun als(p: UUID) = jwt().jwt { it.subject(p.toString()).claim("name", "Test") }

    @BeforeEach
    fun daten() {
        jdbc.sql("insert into konto.gliederung (id, name, typ) values (:id, 'Kreis', 'KV')").param("id", kreis).update()
        listOf(hier, dort).forEach {
            jdbc.sql("insert into konto.gliederung (id, name, typ, parent_id) values (:id, 'Abt', 'OV', :k)").param("id", it).param("k", kreis).update()
        }
        listOf(mitglied, koordination, unterstuetzer, fremd).forEach {
            jdbc.sql("insert into konto.person (id, anzeigename) values (:id, 'P')").param("id", it).update()
        }
        konten.rolleGeben(mitglied, hier, Rolle.MITGLIED)
        konten.rolleGeben(koordination, hier, Rolle.KOORDINATION)
        konten.rolleGeben(unterstuetzer, hier, Rolle.UNTERSTUETZER)
        konten.rolleGeben(fremd, dort, Rolle.KOORDINATION)
    }

    private fun aktion(sichtbarkeit: Sichtbarkeit = Sichtbarkeit.GLIEDERUNG, beginn: Instant = Instant.now().plus(1, ChronoUnit.DAYS)): UUID =
        aktionen.anlegen(
            NeueAktion(hier, AktionsTyp.INFOSTAND, "Stand", beginn = beginn, ende = beginn.plus(2, ChronoUnit.HOURS), sichtbarkeit = sichtbarkeit),
            koordination,
        )

    @Test
    fun `ohne Token kein Zugang`() {
        mvc.get("/api/me").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `interne Aktion gibt es fuer Fremde nicht`() {
        val a = aktion()
        mvc.get("/api/aktionen/$a") { with(als(fremd)) }.andExpect { status { isNotFound() } }
        mvc.get("/api/aktionen/$a/kalender.ics") { with(als(fremd)) }.andExpect { status { isNotFound() } }
        mvc.get("/api/aktionen/$a") { with(als(mitglied)) }.andExpect { status { isOk() } }
    }

    @Test
    fun `Schicht muss zur Aktion gehoeren`() {
        val offen = aktion(Sichtbarkeit.OEFFENTLICH)
        val intern = aktion()
        val fremdeSchicht = aktionen.finde(intern)!!.schichten.single().id
        mvc.post("/api/aktionen/$offen/schichten/$fremdeSchicht/teilnahme") { with(als(fremd)) }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `Anliegen lesen nur Koordination oder wer es aufgenommen hat`() {
        val a = anliegen.aufnehmen(NeuesAnliegen(hier, "HAUSTUER", "Wohnen", "Heizung"), mitglied)
        mvc.get("/api/anliegen/${a.id}") { with(als(fremd)) }.andExpect { status { isForbidden() } }
        mvc.get("/api/anliegen/${a.id}") { with(als(unterstuetzer)) }.andExpect { status { isForbidden() } }
        mvc.get("/api/anliegen/${a.id}") { with(als(mitglied)) }.andExpect { status { isOk() } }
        mvc.get("/api/anliegen/${a.id}") { with(als(koordination)) }.andExpect { status { isOk() } }
        val status = """{"status":"BEANTWORTET"}"""
        mvc.patch("/api/anliegen/${a.id}/status", status, mitglied).andExpect { status { isForbidden() } }
        mvc.patch("/api/anliegen/${a.id}/status", status, fremd).andExpect { status { isForbidden() } }
    }

    @Test
    fun `Plakat-Export nur fuer die Koordination`() {
        mvc.get("/api/plakate/export.csv?gliederung=$hier") { with(als(mitglied)) }.andExpect { status { isForbidden() } }
        mvc.get("/api/plakate/export.csv?gliederung=$hier") { with(als(fremd)) }.andExpect { status { isForbidden() } }
        mvc.get("/api/plakate/export.csv?gliederung=$hier") { with(als(koordination)) }.andExpect { status { isOk() } }
        mvc.get("/api/plakate/uebersicht?gliederung=$hier") { with(als(fremd)) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `Team nur in der eigenen Gliederung`() {
        val k = jdbc.sql("insert into haustuer.kampagne (gliederung_id, titel) values (:g, 'K') returning id").param("g", kreis).query(UUID::class.java).single()
        val r = jdbc.sql("insert into haustuer.route (kampagne_id, gliederung_id, name) values (:k, :g, 'R') returning id")
            .param("k", k).param("g", hier).query(UUID::class.java).single()
        mvc.put("/api/haustuer/routen/$r/team") {
            with(als(fremd)); contentType = MediaType.APPLICATION_JSON; content = """["$fremd"]"""
        }.andExpect { status { isForbidden() } }
        mvc.put("/api/haustuer/routen/$r/team") {
            with(als(koordination)); contentType = MediaType.APPLICATION_JSON; content = """["$fremd"]"""
        }.andExpect { status { isBadRequest() } }
        mvc.put("/api/haustuer/routen/$r/team") {
            with(als(koordination)); contentType = MediaType.APPLICATION_JSON; content = """["$mitglied"]"""
        }.andExpect { status { isNoContent() } }
        // jetzt ist ein Team eingeteilt
        mvc.get("/api/haustuer/routen/$r") { with(als(unterstuetzer)) }.andExpect { status { isForbidden() } }
        mvc.get("/api/haustuer/routen/$r") { with(als(mitglied)) }.andExpect { status { isOk() } }
        mvc.get("/api/haustuer/kampagnen/$k/leitfaden") { with(als(fremd)) }.andExpect { status { isNotFound() } }
        mvc.get("/api/haustuer/kampagnen?gliederung=$hier") { with(als(fremd)) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `Nachbereitung nur wer dabei war`() {
        val a = aktion(beginn = Instant.now().minus(1, ChronoUnit.DAYS))
        val n = """{"teilnehmende":3,"flyer":100}"""
        mvc.put("/api/aktionen/$a/nachbereitung") {
            with(als(mitglied)); contentType = MediaType.APPLICATION_JSON; content = n
        }.andExpect { status { isForbidden() } }
        mvc.put("/api/aktionen/$a/nachbereitung") {
            with(als(koordination)); contentType = MediaType.APPLICATION_JSON; content = n
        }.andExpect { status { isOk() } }
        mvc.get("/api/aktionen/$a/nachbereitung") { with(als(fremd)) }.andExpect { status { isNotFound() } }
        mvc.get("/api/aktionen/auswertung?gliederung=$hier") { with(als(mitglied)) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `Reichweite nur fuer die, die Spontanaktionen starten`() {
        val url = "/api/benachrichtigung/reichweite?gliederung=$hier&lat=52.5&lon=13.5"
        mvc.get(url) { with(als(unterstuetzer)) }.andExpect { status { isForbidden() } }
        mvc.get(url) { with(als(fremd)) }.andExpect { status { isForbidden() } }
        mvc.get(url) { with(als(mitglied)) }.andExpect { status { isOk() } }
    }

    @Test
    fun `Stimmbezirke tauscht nur die Gebietsverwaltung`() {
        mvc.post("/api/gebiete/import?gliederung=$hier&art=STIMMBEZIRK&ab=2026-01-01") {
            with(als(koordination)); contentType = MediaType.APPLICATION_JSON; content = """{"type":"FeatureCollection","features":[]}"""
        }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `Strichliste nicht beliebig hochzaehlen`() {
        val a = aktion()
        mvc.patch("/api/aktionen/$a/strichliste", """{"flyer":1000000}""", mitglied).andExpect { status { isBadRequest() } }
        mvc.patch("/api/aktionen/$a/strichliste", """{"flyer":1}""", fremd).andExpect { status { isNotFound() } }
    }

    @Test
    fun `Gastanmeldung wird gedrosselt`() {
        val s = aktionen.finde(aktion(Sichtbarkeit.OEFFENTLICH))!!.schichten.single().id
        val ip = "203.0.113.${(1..250).random()}"
        repeat(5) { i ->
            mvc.post("/api/oeffentlich/anmeldung") {
                with { it.remoteAddr = ip; it }
                contentType = MediaType.APPLICATION_JSON
                content = """{"schichtId":"$s","vorname":"G","kontakt":"g$i@beispiel.de","einverstanden":true}"""
            }.andExpect { status { isAccepted() } }
        }
        mvc.post("/api/oeffentlich/anmeldung") {
            with { it.remoteAddr = ip; it }
            contentType = MediaType.APPLICATION_JSON
            content = """{"schichtId":"$s","vorname":"G","kontakt":"g9@beispiel.de","einverstanden":true}"""
        }.andExpect { status { isTooManyRequests() } }
    }

    @Test
    fun `Fehler bleiben Fehler und werden nicht zu 401`() {
        mvc.post("/api/oeffentlich/anmeldung") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"schichtId":"${UUID.randomUUID()}","vorname":"G","kontakt":"g@beispiel.de","einverstanden":true}"""
        }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `Konto loeschen ohne Keycloak-Zugang loescht trotzdem die App-Daten`() {
        mvc.delete("/api/me") { with(als(unterstuetzer)) }.andExpect { status { isNoContent() } }
    }

    private fun MockMvc.patch(url: String, body: String, p: UUID) = this.patch(url) {
        with(als(p)); contentType = MediaType.APPLICATION_JSON; content = body
    }
}
