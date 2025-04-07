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
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@Import(TestDatenbank::class)
class SerieTest {

    @Autowired lateinit var c: AktionController
    @Autowired lateinit var repo: AktionRepository
    @Autowired lateinit var konten: Konten
    @Autowired lateinit var jdbc: JdbcClient

    private val ich = UUID.randomUUID()
    private val g = UUID.randomUUID()
    private val jwt = Jwt.withTokenValue("t").header("alg", "none").subject(ich.toString()).build()

    // Samstag vor der Zeitumstellung am 30.03.2025
    private val neu = NeueAktion(
        g, AktionsTyp.INFOSTAND, "Wochenmarkt Roedeliusplatz",
        beginn = Instant.parse("2025-03-22T09:00:00Z"),
        ende = Instant.parse("2025-03-22T12:00:00Z"),
        wiederholung = Wiederholung(LocalDate.of(2025, 4, 12)),
    )

    private fun koordination() {
        jdbc.sql("insert into konto.gliederung (id, name, typ) values (:id, 'Abt. Serie', 'OV')").param("id", g).update()
        jdbc.sql("insert into konto.person (id, anzeigename) values (:id, 'Kim')").param("id", ich).update()
        konten.rolleGeben(ich, g, Rolle.KOORDINATION)
    }

    @Test
    fun `jeden Samstag um 10, auch nach der Zeitumstellung`() {
        val termine = AktionController.woechentlich(neu, LocalDate.of(2025, 4, 12))
        assertEquals(4, termine.size)
        val berlin = termine.map { it.beginn.atZone(ZoneId.of("Europe/Berlin")) }
        assertEquals(listOf(22, 29, 5, 12), berlin.map { it.dayOfMonth })
        assertEquals(setOf(10), berlin.map { it.hour }.toSet())
        assertEquals(Instant.parse("2025-04-05T08:00:00Z"), termine[2].beginn)
    }

    @Test
    fun `Serie anlegen und ab einem Datum absagen`() {
        koordination()
        val erste = c.anlegen(jwt, neu)
        val serie = erste.serieId!!
        val alle = repo.inGliederungen(setOf(g), Instant.parse("2025-03-01T00:00:00Z"), Instant.parse("2025-05-01T00:00:00Z"))
        assertEquals(4, alle.size)
        assertEquals(setOf(serie), alle.map { it.serieId }.toSet())

        val weg = c.serieAbsagen(jwt, serie, Instant.parse("2025-04-01T00:00:00Z"))
        assertEquals(2, weg["abgesagt"])
    }

    @Test
    fun `nicht mehr als ein halbes Jahr`() {
        koordination()
        assertThrows<ResponseStatusException> {
            c.anlegen(jwt, neu.copy(wiederholung = Wiederholung(LocalDate.of(2026, 3, 1))))
        }
    }
}
