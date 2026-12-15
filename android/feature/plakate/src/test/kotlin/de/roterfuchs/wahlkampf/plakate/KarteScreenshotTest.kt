package de.roterfuchs.wahlkampf.plakate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.AbhaengRoute
import de.roterfuchs.wahlkampf.data.Format
import de.roterfuchs.wahlkampf.data.Kontingent
import de.roterfuchs.wahlkampf.data.Motivtausch
import de.roterfuchs.wahlkampf.data.Uebersicht
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.Traeger
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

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
                    KartenUeberlagerung(
                        KartenZustand(plakate, kontingent = Kontingent("Lichtenberg", "PLAKAT", 186, 200)),
                        {}, {}, {}, {}, {}, {},
                        standort = { StandortKnopf(Ortung(sucht = false) {}) },
                    )
                }
            }
        }
    }

    private val motive = listOf(
        Motiv("a", "Motiv A", "Gesicht Wahlkreis"),
        Motiv("b", "Motiv B", "Mieten"),
        Motiv("c", "Motiv C", "Wählen gehen"),
    )

    @Test
    fun position() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            PositionInhalt(
                SetzenZustand(lat = 52.5, lon = 13.5, genauigkeit = 86f, adresse = "Alt-Friedrichsfelde 60"),
                karte = { Box(Modifier.fillMaxSize()) },
                zurueck = {},
                passt = {},
                standort = { StandortKnopf(Ortung(sucht = true) {}) },
            )
        }
    }

    @Test
    fun angaben() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) {
            AngabenInhalt(SetzenZustand(schritt = 2, motive = motive, motiv = motive[0]), {}, {}, {}, {}, {})
        }
    }

    @Test
    fun status() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            StatusInhalt(
                StatusZustand(
                    plakate[0].copy(nummer = 1842, gesetztVonName = "Mehmet Yılmaz"),
                    motive[0],
                    "Gespeichert. Das Plakat ist für deine Abteilung sichtbar.",
                ),
                karte = { Box(Modifier.fillMaxSize()) },
                aendern = {},
                zurueck = {},
            )
        }
    }

    @Test
    fun abhaengen() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            AbhaengenInhalt(
                AbhaengRoute("2025-02-23", "2025-03-02", 214, 61, plakate.drop(1842).ifEmpty { plakate.drop(1) }.take(18), 2400, 80),
                karte = { Box(Modifier.fillMaxSize()) },
                zurueck = {},
                oeffnen = {},
                starten = {},
                heute = LocalDate.of(2025, 2, 26),
            )
        }
    }

    @Test
    fun material() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            MaterialInhalt(
                Uebersicht(
                    300, 214, 86,
                    listOf(Kontingent("Lichtenberg", "PLAKAT", 186, 200), Kontingent("Lichtenberg", "GROSSFLAECHE", 28, 150)),
                    listOf(Motivtausch("Motiv A", "Motiv D", "2025-02-01", 42)),
                ),
                darfSperrzonen = true,
                zurueck = {},
                exportieren = {},
            )
        }
    }
}
