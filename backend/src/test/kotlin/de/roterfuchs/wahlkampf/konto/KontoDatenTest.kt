package de.roterfuchs.wahlkampf.konto

import de.roterfuchs.wahlkampf.TestDatenbank
import de.roterfuchs.wahlkampf.aktion.AktionRepository
import de.roterfuchs.wahlkampf.aktion.AktionsTyp
import de.roterfuchs.wahlkampf.aktion.NeueAktion
import de.roterfuchs.wahlkampf.aktion.Teilnahmen
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.modulith.test.EnableScenarios
import org.springframework.modulith.test.Scenario
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@EnableScenarios
@Import(TestDatenbank::class)
class KontoDatenTest {

    @Autowired lateinit var daten: KontoDaten
    @Autowired lateinit var aktionen: AktionRepository
    @Autowired lateinit var teilnahmen: Teilnahmen
    @Autowired lateinit var jdbc: JdbcClient

    private fun teilnahmen(p: UUID) =
        jdbc.sql("select count(*) from aktion.teilnahme where person_id = :p").param("p", p).query(Int::class.java).single()

    @Test
    fun `Export und Loeschen ueber alle Module`(scenario: Scenario) {
        val p = UUID.randomUUID()
        jdbc.sql("insert into konto.person (id, anzeigename) values (:id, 'Lea Schulz')").param("id", p).update()
        val beginn = Instant.now().plus(2, ChronoUnit.DAYS)
        val a = aktionen.anlegen(NeueAktion(UUID.randomUUID(), AktionsTyp.INFOSTAND, "Infostand Test", beginn = beginn, ende = beginn.plus(2, ChronoUnit.HOURS)), p)
        teilnahmen.anmelden(aktionen.finde(a)!!.schichten.single().id, p)

        val export = daten.export(p)
        assertEquals("Lea Schulz", (export["person"] as Map<*, *>)["name"])
        assertEquals(1, (export["teilnahmen"] as List<*>).size)

        scenario.stimulate { -> daten.loeschen(p) }
            // Listener läuft nach dem Commit, also warten bis 0
            .andWaitForStateChange({ teilnahmen(p) }) { it == 0 }
            .andVerify { n -> assertEquals(0, n) }
    }
}
