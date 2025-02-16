package de.roterfuchs.wahlkampf.konto

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestDatenbank::class)
class EinladungTest {

    @Autowired lateinit var einladungen: Einladungen
    @Autowired lateinit var konten: Konten
    @Autowired lateinit var jdbc: JdbcClient

    private fun abteilung(): UUID {
        val id = UUID.randomUUID()
        jdbc.sql("insert into konto.gliederung (id, name, typ) values (:id, 'Abt. Test', 'OV')").param("id", id).update()
        return id
    }

    private fun person(): UUID {
        val id = UUID.randomUUID()
        jdbc.sql("insert into konto.person (id, anzeigename, art) values (:id, 'Tom', 'UNTERSTUETZER')").param("id", id).update()
        return id
    }

    @Test
    fun `annehmen gibt Rolle, nur einmal`() {
        val g = abteilung()
        val e = einladungen.erstellen(g, UUID.randomUUID())
        assertTrue(e.link.endsWith("/einladung/${e.token}"))
        assertEquals("Abt. Test", einladungen.info(e.token)?.gliederung)

        val p = person()
        assertTrue(einladungen.annehmen(e.token, p))
        assertTrue(konten.hatRolle(p, g, Rolle.UNTERSTUETZER))
        assertFalse(einladungen.annehmen(e.token, person()))
        assertFalse(einladungen.info(e.token)!!.gueltig)
    }

    @Test
    fun abgelaufen() {
        val e = einladungen.erstellen(abteilung(), UUID.randomUUID(), Duration.ofSeconds(-1))
        assertFalse(einladungen.annehmen(e.token, person()))
    }
}
