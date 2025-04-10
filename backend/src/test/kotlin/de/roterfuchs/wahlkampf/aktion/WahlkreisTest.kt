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
class WahlkreisTest {

    @Autowired lateinit var c: WahlkreisController
    @Autowired lateinit var repo: AktionRepository
    @Autowired lateinit var konten: Konten
    @Autowired lateinit var jdbc: JdbcClient

    private fun jwt(p: UUID) = Jwt.withTokenValue("t").header("alg", "none").subject(p.toString()).build()

    @Test
    fun `nur heute und nur im eigenen Kreis mit Abteilungen`() {
        val kreis = UUID.randomUUID()
        val abt = UUID.randomUUID()
        val anderer = UUID.randomUUID()
        jdbc.sql("insert into konto.gliederung (id, name, typ) values (:k, 'Kreis Testhausen', 'KV'), (:x, 'Kreis Nebenan', 'KV')")
            .param("k", kreis).param("x", anderer).update()
        jdbc.sql("insert into konto.gliederung (id, name, typ, parent_id) values (:a, 'Abt. Mitte', 'OV', :k)")
            .param("a", abt).param("k", kreis).update()
        val ich = UUID.randomUUID()
        jdbc.sql("insert into konto.person (id, anzeigename) values (:id, 'Sam')").param("id", ich).update()
        konten.rolleGeben(ich, kreis, Rolle.KANDIDIERENDE)

        val jetzt = Instant.now()
        fun aktion(g: UUID, beginn: Instant) =
            repo.anlegen(NeueAktion(g, AktionsTyp.INFOSTAND, "Stand", beginn = beginn, ende = beginn.plus(1, ChronoUnit.MINUTES)), ich)
        val heute = aktion(abt, jetzt)
        aktion(abt, jetzt.plus(2, ChronoUnit.DAYS))
        aktion(anderer, jetzt)

        val w = c.heute(jwt(ich))
        assertEquals("Testhausen", w.name)
        assertEquals(listOf(heute), w.aktionen.map { it.id })
    }

    @Test
    fun `ohne Rolle gibt es nichts`() {
        assertThrows<ResponseStatusException> { c.heute(jwt(UUID.randomUUID())) }
    }
}
