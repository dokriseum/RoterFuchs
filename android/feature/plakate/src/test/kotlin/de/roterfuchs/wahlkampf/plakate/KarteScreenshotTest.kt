package de.roterfuchs.wahlkampf.plakate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Format
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.Traeger
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class KarteScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val t = Instant.parse("2024-12-12T17:00:00Z")
    private val plakate = List(226) { i ->
        val s = when {
            i < 214 -> PlakatStatus.HAENGT
            i < 223 -> PlakatStatus.BESCHAEDIGT
            else -> PlakatStatus.ENTWENDET
        }
        Plakat("$i", i.toLong(), "g", null, Format.A1, Traeger.LATERNE, 52.5, 13.5, s, t, t)
    }

    @Test
    fun karte() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            // ohne das versucht MapLibre seine native Bibliothek zu laden
            CompositionLocalProvider(LocalInspectionMode provides true) {
                Box(Modifier.fillMaxSize()) {
                    PlakatKarte(plakate, Modifier.fillMaxSize())
                    KartenUeberlagerung(KartenZustand(plakate), {}, {}, {}, {}, {}, {})
                }
            }
        }
    }
}
