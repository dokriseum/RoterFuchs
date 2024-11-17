package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@Import(TestDatenbank::class)
class TeilnahmenTest {

    @Autowired
    lateinit var repo: AktionRepository

    @Autowired
    lateinit var teilnahmen: Teilnahmen

    private val start = Instant.parse("2024-11-23T09:00:00Z")

    private fun schichtMitPlaetzen(plaetze: Int): Pair<UUID, UUID> {
        val id = repo.anlegen(
            NeueAktion(
                gliederungId = UUID.randomUUID(),
                typ = AktionsTyp.INFOSTAND,
                titel = "Test",
                beginn = start,
                ende = start.plusSeconds(7200),
                schichten = listOf(NeueSchicht(start, start.plusSeconds(7200), plaetze)),
            ),
            UUID.randomUUID(),
        )
        return id to repo.finde(id)!!.schichten.single().id
    }

    @Test
    fun `wer zu spaet kommt landet auf der Warteliste`() {
        val (_, schicht) = schichtMitPlaetzen(1)
        assertEquals(TeilnahmeStatus.ANGEMELDET, teilnahmen.anmelden(schicht, UUID.randomUUID()))
        assertEquals(TeilnahmeStatus.WARTELISTE, teilnahmen.anmelden(schicht, UUID.randomUUID()))
    }

    @Test
    fun `beim Abmelden rueckt die erste von der Warteliste nach`() {
        val (aktion, schicht) = schichtMitPlaetzen(1)
        val helga = UUID.randomUUID()
        val mehmet = UUID.randomUUID()
        val lea = UUID.randomUUID()
        teilnahmen.anmelden(schicht, helga)
        teilnahmen.anmelden(schicht, mehmet)
        teilnahmen.anmelden(schicht, lea)

        teilnahmen.abmelden(schicht, helga)

        assertEquals(TeilnahmeStatus.ANGEMELDET, repo.finde(aktion, mehmet)!!.schichten[0].meinStatus)
        assertEquals(TeilnahmeStatus.WARTELISTE, repo.finde(aktion, lea)!!.schichten[0].meinStatus)
    }
}
