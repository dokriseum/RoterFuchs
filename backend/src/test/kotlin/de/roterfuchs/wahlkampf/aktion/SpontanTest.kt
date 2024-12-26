package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.modulith.test.ApplicationModuleTest
import org.springframework.modulith.test.Scenario
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@ApplicationModuleTest(ApplicationModuleTest.BootstrapMode.DIRECT_DEPENDENCIES)
@Import(TestDatenbank::class)
class SpontanTest(private val spontan: Spontanaktionen, private val repo: AktionRepository) {

    @Test
    fun `Start legt Aktion an, meldet an und schickt Event`(scenario: Scenario) {
        val ich = UUID.randomUUID()
        val g = UUID.randomUUID()
        scenario.stimulate { -> spontan.starten(Spontanaktion(g, AktionsTyp.PLAKATE, Ort(52.51, 13.49)), ich) }
            .andWaitForEventOfType(SpontanaktionGestartet::class.java)
            .toArriveAndVerify { e ->
                assertEquals(2000, e.umkreisMeter)
                val a = repo.finde(e.aktionId, ich)!!
                assertTrue(a.spontan)
                assertEquals("Plakatieren", a.titel)
                assertEquals(TeilnahmeStatus.ANGEMELDET, a.schichten.single().meinStatus)
            }
    }
}
