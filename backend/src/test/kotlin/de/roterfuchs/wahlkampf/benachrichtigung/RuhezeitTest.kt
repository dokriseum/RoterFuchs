package de.roterfuchs.wahlkampf.benachrichtigung

import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RuhezeitTest {

    @Test
    fun `abends wird auf den naechsten Morgen verschoben`() {
        val t = Instant.parse("2024-12-28T21:10:00Z") // 22:10 in Berlin
        assertTrue(Ruhezeit.jetzt(t))
        assertEquals(Instant.parse("2024-12-29T07:00:00Z"), Ruhezeit.ende(t))
    }

    @Test
    fun `nach Mitternacht gleicher Tag`() {
        val t = Instant.parse("2024-12-29T01:30:00Z")
        assertEquals(Instant.parse("2024-12-29T07:00:00Z"), Ruhezeit.ende(t))
    }

    @Test
    fun `tagsueber sofort`() {
        val t = Instant.parse("2024-12-29T13:00:00Z")
        assertFalse(Ruhezeit.jetzt(t))
        assertEquals(t, Ruhezeit.ende(t))
    }

    @Test
    fun sommerzeit() {
        // 20:30 UTC = 22:30 MESZ
        assertTrue(Ruhezeit.jetzt(Instant.parse("2025-06-01T20:30:00Z")))
        assertEquals(Instant.parse("2025-06-02T06:00:00Z"), Ruhezeit.ende(Instant.parse("2025-06-01T20:30:00Z")))
    }
}
