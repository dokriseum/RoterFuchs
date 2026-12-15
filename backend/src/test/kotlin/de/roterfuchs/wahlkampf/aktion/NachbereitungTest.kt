package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.TestDatenbank
import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@Import(TestDatenbank::class)
class NachbereitungTest {

    @Autowired lateinit var c: NachbereitungController
    @Autowired lateinit var repo: AktionRepository
    @Autowired lateinit var teilnahmen: Teilnahmen
    @Autowired lateinit var jdbc: JdbcClient
    @Autowired lateinit var konten: Konten

    private val ich = UUID.randomUUID()
    private val jwt = Jwt.withTokenValue("t").header("alg", "none").subject(ich.toString()).build()

    private fun aktion(g: UUID, beginn: Instant): UUID =
        repo.anlegen(NeueAktion(g, AktionsTyp.INFOSTAND, "Wochenmarkt", beginn = beginn, ende = beginn.plus(3, ChronoUnit.HOURS)), ich)

    @Test
    fun `Vorschlag aus Anmeldungen und Strichliste, dann Auswertung`() {
        val g = UUID.randomUUID()
        jdbc.sql("insert into konto.gliederung (id, name, typ) values (:id, 'Abt. Test', 'OV')").param("id", g).update()
        jdbc.sql("insert into konto.person (id, anzeigename) values (:id, 'Ich')").param("id", ich).update()
        konten.rolleGeben(ich, g, Rolle.KOORDINATION)
        val id = aktion(g, Instant.now().minus(1, ChronoUnit.DAYS))
        val schicht = repo.finde(id)!!.schichten.single().id
        teilnahmen.anmelden(schicht, ich)
        teilnahmen.anmelden(schicht, UUID.randomUUID())
        jdbc.sql("insert into aktion.strichliste (aktion_id, gespraeche, flyer, unterstuetzende) values (:id, 14, 120, 2)").param("id", id).update()

        val v = c.lesen(jwt, id)
        assertEquals(2, v.teilnehmende)
        assertEquals(120, v.flyer)

        c.speichern(jwt, id, v.copy(teilnehmende = 3, plakate = 4, freitext = "Regen ab 11"))
        val z = c.auswertung(jwt, g, null).single()
        assertEquals(1, z.aktionen)
        assertEquals(3, z.teilnehmende)
        assertEquals(4, z.plakate)
    }

    @Test
    fun `laufende Aktion nicht nachbereiten`() {
        val id = aktion(UUID.randomUUID(), Instant.now().minus(1, ChronoUnit.HOURS))
        assertThrows<ResponseStatusException> { c.speichern(jwt, id, Nachbereitung(teilnehmende = 2)) }
    }
}
