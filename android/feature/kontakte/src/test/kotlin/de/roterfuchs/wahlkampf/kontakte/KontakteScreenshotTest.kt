package de.roterfuchs.wahlkampf.kontakte

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Feld
import de.roterfuchs.wahlkampf.data.Visitenkarte
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test

class KontakteScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val helga = Visitenkarte(
        "Helga Meier",
        mapOf(
            Feld.FUNKTION to "Vorsitz",
            Feld.GLIEDERUNG to "Abt. Friedrichsfelde/Rummelsburg",
            Feld.EMAIL to "helga.meier@beispiel.de",
            Feld.TELEFON to "0151 2345678",
            Feld.THEMEN to "Bildung, Mieten",
        ),
    )

    @Test
    fun visitenkarte() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) { VisitenkarteInhalt(helga, {}, {}, {}) }
    }

    @Test
    fun teilen() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) { TeilenInhalt(helga, {}) }
    }
}
