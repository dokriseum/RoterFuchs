package de.roterfuchs.wahlkampf.haustuer

import de.roterfuchs.wahlkampf.gebiet.Adresse
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

class LaufreihenfolgeTest {

    private fun a(str: String, nr: Int, lon: Double, lat: Double) = Adresse(UUID.randomUUID(), str, "$nr", 3, lat, lon)

    @Test
    fun `erst die Strasse zu Ende, dann um die Ecke`() {
        val kaskel = (1..5).map { a("Kaskelstr.", it, 13.4765 + it * 0.00015, 52.5000) }
        val lueck = (1..3).map { a("Lückstr.", it, 13.4775 + it * 0.00015, 52.4997) }

        val r = Haustueren.laufreihenfolge((lueck + kaskel).shuffled())

        assertEquals(listOf("1", "2", "3", "4", "5"), r.take(5).map { it.hausnr })
        assertEquals("Lückstr.", r[5].strasse)
    }
}
