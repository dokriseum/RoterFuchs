package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.Ausgeliehen
import de.roterfuchs.wahlkampf.data.Gegenstand
import de.roterfuchs.wahlkampf.data.Genehmigung
import de.roterfuchs.wahlkampf.data.Nachbereitung
import de.roterfuchs.wahlkampf.data.Ort
import de.roterfuchs.wahlkampf.data.Reichweite
import de.roterfuchs.wahlkampf.data.Schicht
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.Strichliste
import de.roterfuchs.wahlkampf.data.Wahlkreis
import de.roterfuchs.wahlkampf.design.WahlkampfTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class AktionenScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private fun t(s: String) = Instant.parse(s)

    private val beispiel = listOf(
        Aktion(
            "1", "g", AktionsTyp.INFOSTAND, "Infostand Nöldnerplatz", "Nöldnerplatz", null,
            t("2024-12-14T09:00:00Z"), t("2024-12-14T13:00:00Z"),
            sichtbarkeit = Sichtbarkeit.OEFFENTLICH,
            schichten = listOf(
                Schicht("s1", t("2024-12-14T09:00:00Z"), t("2024-12-14T11:00:00Z"), 3, 3),
                Schicht("s2", t("2024-12-14T11:00:00Z"), t("2024-12-14T13:00:00Z"), 3, 1),
            ),
        ),
        Aktion(
            "2", "g", AktionsTyp.VERTEILEN, "Flyer am U-Bhf. Tierpark", null, null,
            t("2024-12-14T06:00:00Z"), t("2024-12-14T08:00:00Z"),
            schichten = listOf(Schicht("s3", t("2024-12-14T06:00:00Z"), t("2024-12-14T08:00:00Z"), 4, 4, meinStatus = "ANGEMELDET")),
        ),
        Aktion(
            "3", "g", AktionsTyp.HAUSTUER, "Haustür Kaskelkiez", null, null,
            t("2024-12-15T13:00:00Z"), t("2024-12-15T16:00:00Z"),
            sichtbarkeit = Sichtbarkeit.PARTEIWEIT,
            schichten = listOf(Schicht("s4", t("2024-12-15T13:00:00Z"), t("2024-12-15T16:00:00Z"), 10, 4)),
        ),
    )

    @Test
    fun dunkel() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            AktionenInhalt(AktionenZustand(laedt = false, aktionen = beispiel), true, {}, {}, {})
        }
    }

    @Test
    fun detail() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            AktionDetailInhalt(
                beispiel[0].copy(treffpunkt = "Ausgang S-Bahn"),
                null, {}, {}, {}, {},
                genehmigung = Genehmigung("Bezirksamt Lichtenberg", "LI-2025-0118", "GENEHMIGT", "2025-03-31"),
            )
        }
    }

    @Test
    fun serie() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) {
            AktionDetailInhalt(
                beispiel[0].copy(titel = "Wochenmarkt Roedeliusplatz", treffpunkt = "vor der Glaubenskirche", serieId = "w"),
                null, {}, {}, {}, {},
            )
        }
    }

    @Test
    fun wahlkreis() = paparazzi.snapshot {
        val w = Wahlkreis(
            "k", "Lichtenberg",
            listOf(
                beispiel[0].copy(titel = "Infostand Nöldnerplatz", ort = Ort(52.5036, 13.4855)),
                Aktion(
                    "4", "g", AktionsTyp.HAUSTUER, "Haustür Kaskelkiez", null, Ort(52.5021, 13.4741),
                    t("2024-12-14T13:00:00Z"), t("2024-12-14T16:00:00Z"),
                    schichten = listOf(Schicht("s5", t("2024-12-14T13:00:00Z"), t("2024-12-14T16:00:00Z"), 8, 6)),
                ),
                beispiel[1].copy(
                    titel = "Flyer U-Bhf. Tierpark",
                    beginn = t("2024-12-14T07:00:00Z"),
                    ende = t("2024-12-14T09:00:00Z"),
                    schichten = listOf(Schicht("s3", t("2024-12-14T07:00:00Z"), t("2024-12-14T09:00:00Z"), 4, 3)),
                ),
            ),
        )
        WahlkampfTheme(dunkel = true) {
            WahlkreisInhalt(w, { Box(Modifier.fillMaxSize().background(Color(0xFF1F3A44))) }, {}, {}, jetzt = t("2024-12-14T10:30:00Z"))
        }
    }

    @Test
    fun angemeldet() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) {
            AngemeldetScreen(beispiel[0], beispiel[0].schichten[1], {}, {}, {}, {})
        }
    }

    @Test
    fun hell() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = false) {
            AktionenInhalt(AktionenZustand(laedt = false, aktionen = beispiel), true, {}, {}, {})
        }
    }

    @Test
    fun spontanArt() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            SpontanInhalt(SpontanZustand(), {}, {}, {}, {}, {}, {}, {}, {})
        }
    }

    @Test
    fun spontanWann() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            SpontanInhalt(SpontanZustand(schritt = 3, typ = AktionsTyp.PLAKATE, reichweite = Reichweite(11, 38, true, 4, 9), uhrzeit = "22:10"), {}, {}, {}, {}, {}, {}, {}, {})
        }
    }

    @Test
    fun strichliste() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            StrichlisteInhalt(beispiel[0], Strichliste(23, 140, 2), {}, {}, {}, {})
        }
    }

    @Test
    fun material() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            MaterialAusleihenInhalt(
                listOf(
                    Gegenstand("1", "Pavillon", "LEIHEN", 2, 1, lagerort = "Lager Kreisbüro", ausgeliehen = listOf(Ausgeliehen("a", "m", "Mehmet Yılmaz", bis = t("2024-12-14T17:00:00Z")))),
                    Gegenstand("2", "Klapptisch", "LEIHEN", 3, 3, lagerort = "Lager Kreisbüro"),
                    Gegenstand("3", "Flyer „Bezahlbar wohnen“", "VERBRAUCH", 1200, 1200, knapp = true),
                    Gegenstand("4", "Kugelschreiber", "VERBRAUCH", 300, 300),
                    Gegenstand("5", "Sonnenschirm", "LEIHEN", 1, 0, lagerort = "Lager Kreisbüro", ausgeliehen = listOf(Ausgeliehen("b", "l", "Lea Schulz"))),
                ),
                MaterialFilter.ALLES, "ich", {}, {}, {}, {},
            )
        }
    }

    @Test
    fun nachbereitung() = paparazzi.snapshot {
        WahlkampfTheme(dunkel = true) {
            NachbereitungInhalt("Infostand Wochenmarkt Nöldnerplatz", Nachbereitung(teilnehmende = 4, flyer = 120, gespraeche = 14), null, {}, {}, {})
        }
    }
}
