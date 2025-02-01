package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestDatenbank::class)
class GaesteTest {

    @Autowired lateinit var gaeste: Gaeste
    @Autowired lateinit var repo: AktionRepository
    @Autowired lateinit var jdbc: JdbcClient

    private fun schicht(ende: Instant): UUID {
        val id = repo.anlegen(
            NeueAktion(UUID.randomUUID(), AktionsTyp.INFOSTAND, "Test", beginn = ende.minus(2, ChronoUnit.HOURS), ende = ende),
            UUID.randomUUID(),
        )
        return repo.finde(id)!!.schichten.single().id
    }

    private fun anzahl(s: UUID) = jdbc.sql("select count(*) from aktion.gast where schicht_id = :s").param("s", s).query(Int::class.java).single()

    @Test
    fun `Link geht nur einmal`() {
        val token = gaeste.anmelden(GastAnmeldung(schicht(Instant.now().plus(3, ChronoUnit.DAYS)), "Tom", "tom@beispiel.de", true))
        assertTrue(gaeste.bestaetigen(token))
        assertFalse(gaeste.bestaetigen(token))
    }

    @Test
    fun `nach 30 Tagen geloescht`() {
        val alt = schicht(Instant.now().minus(31, ChronoUnit.DAYS))
        val neu = schicht(Instant.now().minus(29, ChronoUnit.DAYS))
        gaeste.bestaetigen(gaeste.anmelden(GastAnmeldung(alt, "A", "a@beispiel.de", true)))
        gaeste.bestaetigen(gaeste.anmelden(GastAnmeldung(neu, "B", "b@beispiel.de", true)))

        gaeste.aufraeumen()

        assertEquals(0, anzahl(alt))
        assertEquals(1, anzahl(neu))
    }
}
