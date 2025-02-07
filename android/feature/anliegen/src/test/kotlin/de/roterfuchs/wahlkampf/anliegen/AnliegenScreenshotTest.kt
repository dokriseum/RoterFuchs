package de.roterfuchs.wahlkampf.anliegen

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Anliegen
import de.roterfuchs.wahlkampf.data.Stelle
import de.roterfuchs.wahlkampf.data.Zustaendig
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant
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

    @Test
    fun weiterleiten() = paparazzi.snapshot {
        val a = Anliegen(
            "a", 318, "HAUSTUER", "Wohnen", "Hausverwaltung reagiert seit Monaten nicht auf Schimmel im Treppenhaus.",
            "1104", "NEU", antwortGewuenscht = true, erstellt = Instant.parse("2025-02-03T14:42:00Z"),
        )
        val stellen = listOf(
            Zustaendig(Stelle.ABTEILUNG, "Abt. Friedrichsfelde/Rummelsburg", "Abteilung"),
            Zustaendig(Stelle.KANDIDIERENDE, "Kandidierende im Wahlkreis", "Wahlkreis Lichtenberg"),
            Zustaendig(Stelle.FRAKTION, "Fraktion", "BVV Lichtenberg"),
            Zustaendig(Stelle.FACHREFERAT, "Fachreferat Parteivorstand", "Wohnen und Bauen"),
        )
        WahlkampfTheme(dunkel = true) {
            WeiterleitenInhalt(a, stellen, stellen[1], false, {}, {}, {})
        }
    }
}
