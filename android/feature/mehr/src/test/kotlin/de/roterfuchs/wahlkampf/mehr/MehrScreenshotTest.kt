package de.roterfuchs.wahlkampf.mehr

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.BenachrichtigungEinstellung
import de.roterfuchs.wahlkampf.data.Darstellung
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.data.RollenZuordnung
import de.roterfuchs.wahlkampf.data.lokal.Ausstehend
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test

class MehrScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    // 03.02.2025, 14:05 Uhr
    private val t = 1_738_587_900_000L

    @Test
    fun abgleich() = paparazzi.snapshot {
        val liste = listOf(
            Ausstehend(1, "BESUCH", "t1", "{}", t),
            Ausstehend(2, "PLAKAT", "p1", "{}", t + 120_000),
            Ausstehend(3, "ANLIEGEN", "Wohnen", "{}", t + 300_000),
            Ausstehend(
                4,
                "STATUS",
                "p2",
                """{"status":"BESCHAEDIGT","am":"2025-02-03T13:10:00Z"}""",
                t + 400_000,
                konflikt = """{"id":"p2","nummer":1842,"gliederungId":"g","format":"A1","traeger":"LATERNE","lat":52.5,"lon":13.5,""" +
                    """"status":"ABGEHAENGT","gesetztAm":"2025-01-20T10:00:00Z","statusAm":"2025-02-03T13:20:00Z"}""",
            ),
        )
        WahlkampfTheme(dunkel = true) {
            AbgleichInhalt(liste, {}, {}, {}, {})
        }
    }

    private val ich = Ich("1", "Helga Meier", listOf(RollenZuordnung("g", "Abt. Friedrichsfelde/Rummelsburg", "OV", "MITGLIED")))

    @Test
    fun mehr() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) { MehrInhalt(ich, "g", 3, Darstellung.SYSTEM, {}, {}, {}, {}, {}, {}, {}) }
    }

    @Test
    fun englisch() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "en"))
        paparazzi.snapshot {
            WahlkampfTheme(dunkel = false) { MehrInhalt(ich, "g", 1, Darstellung.HELL, {}, {}, {}, {}, {}, {}, {}) }
        }
    }

    @Test
    fun benachrichtigungen() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) { BenachrichtigungenInhalt(BenachrichtigungEinstellung(spontan = true), false, {}, {}, {}) }
    }

    @Test
    fun konto() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) { KontoInhalt(null, {}, {}, {}, {}) }
    }
}
