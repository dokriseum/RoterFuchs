package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.sql.Timestamp
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestDatenbank::class)
class GaesteTest {

    @Autowired lateinit var gaeste: Gaeste
    @Autowired lateinit var repo: AktionRepository
    @Autowired lateinit var jdbc: JdbcClient

    private fun schicht(ende: Instant, sichtbarkeit: Sichtbarkeit = Sichtbarkeit.OEFFENTLICH): UUID {
        val id = repo.anlegen(
            NeueAktion(
                UUID.randomUUID(),
                AktionsTyp.INFOSTAND,
                "Test",
                beginn = ende.minus(2, ChronoUnit.HOURS),
                ende = ende,
                sichtbarkeit = sichtbarkeit,
            ),
            UUID.randomUUID(),
        )
        return repo.finde(id)!!.schichten.single().id
    }

    private fun bald() = schicht(Instant.now().plus(3, ChronoUnit.DAYS))

    private fun anzahl(s: UUID) = jdbc.sql("select count(*) from aktion.gast where schicht_id = :s").param("s", s).query(Int::class.java).single()

    private fun gast(s: UUID, kontakt: String) {
        jdbc.sql("insert into aktion.gast (schicht_id, vorname, kontakt, token, bestaetigt_am) values (:s, 'A', :k, :t, :b)")
            .param("s", s)
            .param("k", kontakt)
            .param("t", UUID.randomUUID().toString())
            .param("b", Timestamp.from(Instant.now()))
            .update()
    }

    @Test
    fun `Link geht nur einmal`() {
        val token = assertNotNull(gaeste.anmelden(GastAnmeldung(bald(), "Tom", "tom@beispiel.de", true)))
        assertTrue(token.length >= 32)
        assertTrue(gaeste.bestaetigen(token))
        assertFalse(gaeste.bestaetigen(token))
    }

    @Test
    fun `nur oeffentliche und kommende Schichten`() {
        val intern = schicht(Instant.now().plus(3, ChronoUnit.DAYS), Sichtbarkeit.GLIEDERUNG)
        val vorbei = schicht(Instant.now().minus(1, ChronoUnit.DAYS))
        assertNull(gaeste.anmelden(GastAnmeldung(intern, "Eva", "eva@beispiel.de", true)))
        assertNull(gaeste.anmelden(GastAnmeldung(vorbei, "Eva", "eva@beispiel.de", true)))
        assertEquals(0, anzahl(intern) + anzahl(vorbei))
    }

    @Test
    fun `dieselbe Adresse nicht beliebig oft`() {
        val s = bald()
        gaeste.anmelden(GastAnmeldung(s, "Ole", "Ole@Beispiel.de ", true))
        assertEquals("", gaeste.anmelden(GastAnmeldung(s, "Ole", "ole@beispiel.de", true)))
        repeat(4) { gaeste.anmelden(GastAnmeldung(bald(), "Ole", "ole@beispiel.de", true)) }
        val offen = jdbc.sql("select count(*) from aktion.gast where kontakt = 'ole@beispiel.de'").query(Int::class.java).single()
        assertEquals(3, offen)
    }

    @Test
    fun `nach 30 Tagen geloescht`() {
        val alt = schicht(Instant.now().minus(31, ChronoUnit.DAYS))
        val neu = schicht(Instant.now().minus(29, ChronoUnit.DAYS))
        gast(alt, "a@beispiel.de")
        gast(neu, "b@beispiel.de")

        gaeste.aufraeumen()

        assertEquals(0, anzahl(alt))
        assertEquals(1, anzahl(neu))
    }
}
