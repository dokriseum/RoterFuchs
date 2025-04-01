package de.roterfuchs.wahlkampf.orte

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Grund
import de.roterfuchs.wahlkampf.data.OrtTyp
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
}
