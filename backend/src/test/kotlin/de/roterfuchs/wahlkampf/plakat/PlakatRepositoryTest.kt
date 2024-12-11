package de.roterfuchs.wahlkampf.plakat

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs

@SpringBootTest
@Import(TestDatenbank::class)
class PlakatRepositoryTest {

    @Autowired
    lateinit var repo: PlakatRepository

    private val g = UUID.randomUUID()
    private val mehmet = UUID.randomUUID()
    private val lea = UUID.randomUUID()

    private fun neues(id: UUID = UUID.randomUUID()) =
        NeuesPlakat(id, g, null, Format.A1, Traeger.LATERNE, 52.5101, 13.4902, Instant.parse("2024-12-12T18:00:00Z"))

    @Test
    fun `doppelt gesendetes Plakat wird nur einmal angelegt`() {
        val p = neues()
        val erstes = repo.setzen(p, mehmet)
        val zweites = repo.setzen(p, mehmet)
        assertEquals(erstes.nummer, zweites.nummer)
        assertEquals(1, repo.inGliederungen(setOf(g), null, null, null).count { it.id == p.id })
    }

    @Test
    fun `aelterer Status von offline gibt Konflikt`() {
        val p = repo.setzen(neues(), mehmet)
        repo.status(p.id, StatusAenderung(PlakatStatus.ABGEHAENGT, Instant.parse("2024-12-14T14:20:00Z")), lea)

        val e = repo.status(p.id, StatusAenderung(PlakatStatus.BESCHAEDIGT, Instant.parse("2024-12-14T14:10:00Z")), mehmet)

        assertIs<StatusErgebnis.Konflikt>(e)
        assertEquals(PlakatStatus.ABGEHAENGT, e.aktuell.status)
    }

    @Test
    fun `mit erzwingen gewinnt der eigene Stand`() {
        val p = repo.setzen(neues(), mehmet)
        repo.status(p.id, StatusAenderung(PlakatStatus.ABGEHAENGT, Instant.parse("2024-12-14T14:20:00Z")), lea)
        val e = repo.status(p.id, StatusAenderung(PlakatStatus.BESCHAEDIGT, Instant.parse("2024-12-14T14:10:00Z")), mehmet, erzwingen = true)
        assertIs<StatusErgebnis.Gespeichert>(e)
        assertEquals(PlakatStatus.BESCHAEDIGT, e.plakat.status)
    }
}
