package de.roterfuchs.wahlkampf.kontakte

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Einladung
import de.roterfuchs.wahlkampf.data.Feld
import de.roterfuchs.wahlkampf.data.Visitenkarte
import de.roterfuchs.wahlkampf.data.lokal.Kontakt
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant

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

    @Test
    fun liste() = paparazzi.snapshot {
        val t = 1_734_600_000_000L
        val liste = listOf(
            Kontakt(1, "Tom", "Infostand Nöldnerplatz", "will plakatieren", t),
            Kontakt(2, "Lea Schulz", "Haustür Kaskelkiez", null, t - 13 * 86_400_000L),
            Kontakt(3, "Ahmet K.", "Bürgerdialog", "Nachbarschaftsverein", t - 21 * 86_400_000L),
        )
        WahlkampfTheme(dunkel = true) { KontakteInhalt(liste, "", {}, {}, {}, {}) }
    }

    @Test
    fun einladen() = paparazzi.snapshot {
        val e = Einladung("x7Kq2", "http://localhost:8080/einladung/x7Kq2mVbT0aRwQ9e", Instant.parse("2025-02-23T12:00:00Z"), "https://www.spd.de/")
        WahlkampfTheme(dunkel = true) { EinladenInhalt(Result.success(e), {}, {}, {}, { _, _ -> }) }
    }
}
