package de.roterfuchs.wahlkampf.ort

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

@SpringBootTest
@Import(TestDatenbank::class)
class OrteTest {

    @Autowired lateinit var orte: Orte
    @Autowired lateinit var jdbc: JdbcClient

    @Test
    fun `Schnitt je Ort, alte Bewertungen zaehlen nicht`() {
        val g = UUID.randomUUID()
        val noeldner = "Nöldnerplatz, Ausgang S-Bahn"
        orte.bewerten(Bewertung(g, noeldner, 52.5034, 13.4851, OrtTyp.INFOSTAND, 5, setOf(Grund.LAUFKUNDSCHAFT, Grund.WETTERSCHUTZ)), UUID.randomUUID())
        orte.bewerten(Bewertung(g, noeldner, 52.5036, 13.4853, OrtTyp.INFOSTAND, 4, setOf(Grund.LAUFKUNDSCHAFT)), UUID.randomUUID())
        orte.bewerten(Bewertung(g, "U-Bhf. Friedrichsfelde", 52.5057, 13.5128, OrtTyp.INFOSTAND, 2), UUID.randomUUID())
        orte.bewerten(Bewertung(g, noeldner, 52.5034, 13.4851, OrtTyp.PLAKAT, 1), UUID.randomUUID())
        orte.bewerten(Bewertung(g, "U-Bhf. Friedrichsfelde", 52.5057, 13.5128, OrtTyp.INFOSTAND, 5), UUID.randomUUID())
        jdbc.sql("update ort.bewertung set am = now() - interval '25 months' where sterne = 5 and name like 'U-Bhf.%'").update()

        val liste = orte.beste(setOf(g), OrtTyp.INFOSTAND)
        assertEquals(listOf(noeldner, "U-Bhf. Friedrichsfelde"), liste.map { it.name })
        assertEquals(4.5, liste[0].schnitt, 0.01)
        assertEquals(2, liste[0].anzahl)
        assertEquals(Grund.LAUFKUNDSCHAFT, liste[0].gruende.first())
        assertEquals(1, liste[1].anzahl)
    }

    @Test
    fun `Warnung erst ab zwei Meldungen am selben Ort`() {
        val g = UUID.randomUUID()
        val k = setOf(Grund.KONFLIKTE)
        orte.bewerten(Bewertung(g, "Bahnhof", 52.5, 13.5, OrtTyp.VERTEILEN, 2, k), UUID.randomUUID())
        assertNull(orte.warnungen(setOf(g)))
        orte.bewerten(Bewertung(g, "Bahnhof", 52.5, 13.5, OrtTyp.INFOSTAND, 1, k), UUID.randomUUID())
        orte.bewerten(Bewertung(g, "Markt", 52.51, 13.49, OrtTyp.INFOSTAND, 3, k), UUID.randomUUID())
        assertEquals(1, orte.warnungen(setOf(g))?.orte)
    }
}
