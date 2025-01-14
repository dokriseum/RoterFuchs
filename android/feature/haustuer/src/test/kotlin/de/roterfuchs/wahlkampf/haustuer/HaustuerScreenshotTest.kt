package de.roterfuchs.wahlkampf.haustuer

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Einwand
import de.roterfuchs.wahlkampf.data.Ergebnis
import de.roterfuchs.wahlkampf.data.Frage
import de.roterfuchs.wahlkampf.data.Kampagne
import de.roterfuchs.wahlkampf.data.Leitfaden
import de.roterfuchs.wahlkampf.data.Route
import de.roterfuchs.wahlkampf.data.RouteKurz
import de.roterfuchs.wahlkampf.data.Tuer
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test

class HaustuerScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val frage = Frage("thema", "Welches Thema ist hier im Kiez gerade am wichtigsten?", listOf("Mieten und Wohnen", "Bus, Bahn, Radwege", "Kitas und Schulen", "Sicherheit", "Etwas anderes"))
    private val tueren = List(12) { i ->
        Tuer("$i", "Kaskelstr.", "${(i + 1) * 2}", if (i % 3 == 2) 6 else 3, 52.5, 13.47, i, if (i < 5) Ergebnis.GESPRAECH else null)
    }

    @Test
    fun routeWaehlen() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            RouteWaehlenInhalt(
                WahlZustand(
                    laedt = false,
                    kampagne = Kampagne("k", "Bezahlbar wohnen", "3 Fragen vom Landesverband, 1 Zusatzfrage von eurer Abteilung", "2025-02-28", listOf(frage)),
                    routen = listOf(
                        RouteKurz("3", "Route 3 · Kaskelkiez", 48, 21, listOf("Helga Meier", "Tom Becker")),
                        RouteKurz("4", "Route 4 · Türrschmidtstraße", 62, 0, emptyList()),
                    ),
                    gewaehlt = "3",
                ),
                {}, {}, {}, {},
            )
        }
    }

    @Test
    fun laufroute() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) { LaufrouteInhalt(Route("3", "Route 3 · Kaskelkiez", "k", tueren), {}, {}) }
    }

    @Test
    fun anDerTuer() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) { AnDerTuerInhalt(tueren[5], 6, 12, {}, {}) }
    }

    @Test
    fun frage() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) { FrageInhalt(frage, 1, 4, "Mieten und Wohnen", {}, {}, {}) }
    }

    @Test
    fun leitfaden() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            LeitfadenInhalt(
                Leitfaden(
                    "„Guten Tag, ich bin aus der Nachbarschaft und für die SPD unterwegs. Haben Sie zwei Minuten?“",
                    "Hier steht die Botschaft, die die Kampagnenleitung vorgibt.",
                    listOf(Einwand("„Ihr seid doch alle gleich.“", "Zuhören."), Einwand("„Ich wähle sowieso nicht.“", "Nicht überreden.")),
                    "Wird es unangenehm: freundlich verabschieden, weitergehen, Vorfall in der App melden.",
                    "2025-01-01",
                ),
                offline = true,
                zurueck = {},
            )
        }
    }
}
