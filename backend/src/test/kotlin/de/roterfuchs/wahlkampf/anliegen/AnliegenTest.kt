package de.roterfuchs.wahlkampf.anliegen

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestDatenbank::class)
class AnliegenTest {

    @Autowired lateinit var s: AnliegenService

    @Test
    fun `ohne Kontakt kein Link`() {
        val a = s.aufnehmen(NeuesAnliegen(UUID.randomUUID(), "INFOSTAND", "Verkehr", "Ampel zu kurz"), UUID.randomUUID())
        assertNull(a.token)
        assertEquals(AnliegenStatus.NEU, a.verlauf.single().status)
    }

    @Test
    fun `Kontakt loeschen, Anliegen bleibt`() {
        val a = s.aufnehmen(
            NeuesAnliegen(UUID.randomUUID(), "HAUSTUER", "Wohnen", "Schimmel im Treppenhaus", kontakt = Kontakt("Sabine", "sabine@beispiel.de")),
            UUID.randomUUID(),
        )
        val token = assertNotNull(a.token)
        assertTrue(token.startsWith("${a.nummer}-"))

        assertTrue(s.kontaktLoeschen(token))

        val danach = s.finde(a.id)!!
        assertEquals("Schimmel im Treppenhaus", danach.text)
        assertNull(danach.token)
        assertNull(s.perToken(token))
    }
}
