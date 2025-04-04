package de.roterfuchs.wahlkampf.orte

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Grund
import de.roterfuchs.wahlkampf.data.GuterOrt
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.data.Tageszeit
import de.roterfuchs.wahlkampf.data.Warnung
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test

class OrteScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    @Test
    fun bewerten() = paparazzi.snapshot {
        val e = Entwurf("Nöldnerplatz, Ausgang S-Bahn", 52.5034, 13.4851, OrtTyp.INFOSTAND, 4, setOf(Grund.LAUFKUNDSCHAFT, Grund.WETTERSCHUTZ))
        WahlkampfTheme(dunkel = true) {
            BewertenInhalt(e, null, { _, _ -> Box(Modifier.fillMaxSize().background(Color(0xFF2B3A42))) }, {}, {}, {})
        }
    }

    @Test
    fun standorte() = paparazzi.snapshot {
        val orte = listOf(
            GuterOrt("Nöldnerplatz, Ausgang S-Bahn", 52.5034, 13.4851, 4.6, 31, listOf(Grund.LAUFKUNDSCHAFT)),
            GuterOrt("U-Bhf. Friedrichsfelde, Ausgang Schloßstr.", 52.5057, 13.5128, 4.1, 18, listOf(Grund.STROM)),
        )
        val w = Warnung(2, "An 2 Orten wurden Teams mehrfach angefeindet. Details nur zusammengefasst.")
        WahlkampfTheme(dunkel = true) {
            StandorteInhalt(OrtTyp.INFOSTAND, Tageszeit.VORMITTAG, orte, w, { Box(Modifier.fillMaxSize().background(Color(0xFF2B3A42))) }, {}, {}, {}, {})
        }
    }
}
