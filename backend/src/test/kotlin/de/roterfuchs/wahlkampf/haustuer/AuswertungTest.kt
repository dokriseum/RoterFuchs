package de.roterfuchs.wahlkampf.haustuer

import de.roterfuchs.wahlkampf.TestDatenbank
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestDatenbank::class)
class AuswertungTest {

    @Autowired
    lateinit var h: Haustueren

    @Autowired
    lateinit var jdbc: JdbcClient

    private val g = UUID.randomUUID()
    private val ich = UUID.randomUUID()
    private val frage = Frage("thema", "Thema?", listOf("Mieten", "Bus"))

    private fun kampagne(): UUID = jdbc.sql("insert into haustuer.kampagne (gliederung_id, titel) values (:g, 'Test') returning id")
        .param("g", g).query(UUID::class.java).single()

    private fun route(k: UUID, tueren: Int, klingeln: Int): List<UUID> {
        val r = jdbc.sql("insert into haustuer.route (kampagne_id, gliederung_id, name) values (:k, :g, 'R') returning id")
            .param("k", k).param("g", g).query(UUID::class.java).single()
        return (1..tueren).map { n ->
            jdbc.sql(
                """
                insert into haustuer.tuer (route_id, strasse, hausnr, klingeln, position, reihenfolge)
                values (:r, 'Teststr.', :n, :kl, st_setsrid(st_makepoint(13.4, 52.5), 4326)::geography, :i) returning id
                """
            ).param("r", r).param("n", "$n").param("kl", klingeln).param("i", n).query(UUID::class.java).single()
        }
    }

    @Test
    fun `kleine Route zaehlt nicht mit`() {
        val k = kampagne()
        // 2 Türen mit je 1 Klingel: nur 2 Haushalte
        route(k, 2, 1).forEach { h.besuchen(it, Besuch(1, 1, listOf(AnDerTuer(Ergebnis.GESPRAECH, mapOf("thema" to "Mieten")))), ich) }

        val a = h.auswertung(k, listOf(frage), setOf(g))

        assertEquals(0, a.routenMitgezaehlt)
        assertEquals(1, a.routenZuKlein)
        assertNull(a.fragen.single().antworten)
    }

    @Test
    fun `ab fuenf Haushalten und fuenf Antworten gibt es Zahlen`() {
        val k = kampagne()
        val t = route(k, 6, 3)
        t.forEachIndexed { i, id ->
            h.besuchen(id, Besuch(3, 1, listOf(AnDerTuer(Ergebnis.GESPRAECH, mapOf("thema" to if (i < 4) "Mieten" else "Bus")))), ich)
        }

        val a = h.auswertung(k, listOf(frage), setOf(g))

        assertEquals(18, a.haushalte)
        assertEquals(listOf(AntwortZahl("Mieten", 4), AntwortZahl("Bus", 2)), a.fragen.single().antworten)
    }

    @Test
    fun `Haus mit mehreren offenen Tueren`() {
        val k = kampagne()
        val t = route(k, 1, 4).single()
        // vor Ort sind es 6 Klingeln statt 4, 3 machen auf
        val tueren = listOf(
            AnDerTuer(Ergebnis.GESPRAECH, mapOf("thema" to "Mieten")),
            AnDerTuer(Ergebnis.GESPRAECH, mapOf("thema" to "Bus")),
            AnDerTuer(Ergebnis.KEIN_INTERESSE),
        )
        h.besuchen(t, Besuch(6, 3, tueren), ich)

        val r = jdbc.sql("select route_id from haustuer.tuer where id = :t").param("t", t).query(UUID::class.java).single()
        val haus = h.route(r)!!.tueren.single()
        assertEquals(6, haus.klingeln)
        assertEquals(3, haus.geoeffnet)
        assertEquals(2, haus.gespraeche)
        assertEquals(1, haus.keinInteresse)
        assertEquals(6, h.routen(k, g).single().erledigt)
    }

    @Test
    fun `Zahlen muessen zusammenpassen`() {
        assertTrue(Besuch(6, 0).stimmt())
        assertFalse(Besuch(3, 4, List(4) { AnDerTuer(Ergebnis.MATERIAL) }).stimmt())
        assertFalse(Besuch(3, 2, listOf(AnDerTuer(Ergebnis.MATERIAL))).stimmt())
        assertFalse(Besuch(0, 0).stimmt())
    }
}
