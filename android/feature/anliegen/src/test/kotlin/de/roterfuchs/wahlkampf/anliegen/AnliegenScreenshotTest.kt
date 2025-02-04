package de.roterfuchs.wahlkampf.anliegen

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime

class AnliegenScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    @Test
    fun aufnehmen() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            AnliegenInhalt(
                Quelle.HAUSTUER,
                "Wohnen",
                "Hausverwaltung reagiert seit Monaten nicht auf Schimmel im Treppenhaus.",
                antwort = false,
                fehler = false,
                {}, {}, {}, {}, {}, {},
            )
        }
    }

    @Test
    fun einwilligung() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) {
            EinwilligungInhalt({}, {}, jetzt = LocalTime.of(15, 42))
        }
    }
}
