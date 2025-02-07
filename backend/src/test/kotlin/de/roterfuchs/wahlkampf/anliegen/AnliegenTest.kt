package de.roterfuchs.wahlkampf.anliegen

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.time.LocalDate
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

    @Test
    fun `weiterleiten setzt Frist, Antwort loescht Kontakt`() {
        val a = s.aufnehmen(
            NeuesAnliegen(UUID.randomUUID(), "HAUSTUER", "Wohnen", "Aufzug seit Wochen kaputt", kontakt = Kontakt("Murat", "0176 1234567", "SMS", "tr")),
            UUID.randomUUID(),
        )
        val w = s.weiterleiten(a.id, Zustaendig(Stelle.FRAKTION, "Fraktion", "BVV Lichtenberg"))!!
        assertEquals(AnliegenStatus.WEITERGELEITET, w.status)
        assertEquals(LocalDate.now().plusDays(14), w.frist)
        assertEquals("an Fraktion", w.verlauf.last().text)

        val b = s.status(a.id, StatusAenderung(AnliegenStatus.BEANTWORTET, "Hausverwaltung angeschrieben"))!!
        assertNull(b.frist)
        assertNotNull(s.perToken(a.token!!))
        assertNull(s.weiterleiten(a.id, Zustaendig(Stelle.ABTEILUNG, "Abt. Karlshorst", "Abteilung")))
    }
}
