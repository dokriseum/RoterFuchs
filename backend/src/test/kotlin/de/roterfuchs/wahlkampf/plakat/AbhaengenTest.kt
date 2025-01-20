package de.roterfuchs.wahlkampf.plakat

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AbhaengenTest {

    @Test
    fun `ein Breitengrad sind rund 111 km`() {
        assertEquals(111_195.0, Abhaengen.meter(52.0, 13.0, 53.0, 13.0), 50.0)
    }

    @Test
    fun `Brandenburger Tor bis Fernsehturm`() {
        // etwa 2,2 km Luftlinie
        assertEquals(2200.0, Abhaengen.meter(52.5163, 13.3777, 52.5208, 13.4094), 100.0)
    }
}
