package de.roterfuchs.wahlkampf

import org.junit.Assert.assertNull
import org.junit.Test

class OhneDemoTest {

    @Test
    fun `prod hat keine Demo-Klassen`() {
        for (name in listOf("OfflineDemo", "DemoServer", "DemoDaten", "TestkontenKt")) {
            val klasse = runCatching { Class.forName("de.roterfuchs.wahlkampf.demo.$name") }.getOrNull()
            assertNull("$name darf in prod nicht drin sein", klasse)
        }
    }
}
