package de.roterfuchs.wahlkampf.demo

import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.Anliegen
import de.roterfuchs.wahlkampf.data.Ausgeliehen
import de.roterfuchs.wahlkampf.data.BenachrichtigungEinstellung
import de.roterfuchs.wahlkampf.data.Bewertung
import de.roterfuchs.wahlkampf.data.Einwand
import de.roterfuchs.wahlkampf.data.Format
import de.roterfuchs.wahlkampf.data.Frage
import de.roterfuchs.wahlkampf.data.Gegenstand
import de.roterfuchs.wahlkampf.data.Genehmigung
import de.roterfuchs.wahlkampf.data.Grund
import de.roterfuchs.wahlkampf.data.Kampagne
import de.roterfuchs.wahlkampf.data.Leitfaden
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.Motivtausch
import de.roterfuchs.wahlkampf.data.Nachbereitung
import de.roterfuchs.wahlkampf.data.Nachricht
import de.roterfuchs.wahlkampf.data.Ort
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.Route
import de.roterfuchs.wahlkampf.data.Schicht
import de.roterfuchs.wahlkampf.data.Schritt
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.Stelle
import de.roterfuchs.wahlkampf.data.Strichliste
import de.roterfuchs.wahlkampf.data.Traeger
import de.roterfuchs.wahlkampf.data.Tuer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")

class Teilnahme(val schicht: String, val person: String, var status: String)

/** Startbestand der Demo. Alle Zeiten hängen am heutigen Tag, damit „Heute“ nie leer ist. */
class DemoDaten(private val heute: LocalDate = LocalDate.now(BERLIN)) {

    private fun um(tag: Long, stunde: Int, minute: Int = 0): Instant =
        heute.plusDays(tag).atTime(LocalTime.of(stunde, minute)).atZone(BERLIN).toInstant()

    private fun schichten(id: String, tag: Long, von: Int, bis: Int, plaetze: Int, teile: Int = 1): List<Schicht> {
        val laenge = (bis - von) * 60 / teile
        return (0 until teile).map { i ->
            val b = um(tag, von).plus((i * laenge).toLong(), ChronoUnit.MINUTES)
            Schicht("$id-s${i + 1}", b, b.plus(laenge.toLong(), ChronoUnit.MINUTES), plaetze)
        }
    }

    private fun aktion(
        id: String, g: String, typ: AktionsTyp, titel: String, ortText: String, ort: Ort, tag: Long, von: Int, bis: Int,
        plaetze: Int, teile: Int = 1, sicht: Sichtbarkeit = Sichtbarkeit.GLIEDERUNG, treffpunkt: String? = null,
        material: String? = null, serie: String? = null,
    ) = Aktion(
        id, g, typ, titel, ortText, ort, um(tag, von), um(tag, bis),
        treffpunkt = treffpunkt, personenBenoetigt = plaetze * teile, material = material,
        sichtbarkeit = sicht, schichten = schichten(id, tag, von, bis, plaetze, teile), serieId = serie,
    )

    val aktionen = mutableListOf(
        aktion(
            "a-infostand", OV, AktionsTyp.INFOSTAND, "Infostand Nöldnerplatz", "Nöldnerplatz, Ausgang S-Bahn",
            Ort(52.5034, 13.4851), 0, 10, 14, 3, teile = 2, sicht = Sichtbarkeit.OEFFENTLICH,
            treffpunkt = "Am Zeitungskiosk", material = "Pavillon, Tisch, 300 Flyer",
        ),
        aktion(
            "a-haustuer", OV, AktionsTyp.HAUSTUER, "Haustür Kaskelkiez", "Kaskelstr. / Türrschmidtstr.",
            Ort(52.5021, 13.4741), 0, 14, 17, 6, treffpunkt = "Vor dem Späti Kaskelstr. 20",
        ),
        aktion(
            "a-verteilen", OV, AktionsTyp.VERTEILEN, "Flyer U-Bhf. Tierpark", "U-Bhf. Tierpark, Ausgang Am Tierpark",
            Ort(52.4975, 13.5232), 0, 7, 9, 4,
        ),
        aktion(
            "a-plakate", OV, AktionsTyp.PLAKATE, "Plakate Rummelsburg", "Hauptstraße bis Rummelsburger Bucht",
            Ort(52.4980, 13.4930), 1, 16, 19, 4, treffpunkt = "Lager in der Geschäftsstelle", material = "40 Plakate A1, Kabelbinder",
        ),
        aktion(
            "a-versammlung", OV, AktionsTyp.VERANSTALTUNG, "Mitgliederversammlung", "Kiezladen Weitlingstr. 22",
            Ort(52.5079, 13.4893), 5, 19, 21, 30,
        ),
        aktion(
            "a-gestern", OV, AktionsTyp.INFOSTAND, "Infostand Bahnhof Lichtenberg", "Weitlingstr., vor dem Bahnhof",
            Ort(52.5101, 13.4977), -1, 10, 13, 3,
        ),
        aktion(
            "a-karlshorst", KARLSHORST, AktionsTyp.INFOSTAND, "Infostand Treskowallee", "Treskowallee, S-Bhf. Karlshorst",
            Ort(52.4808, 13.5263), 0, 15, 18, 3, sicht = Sichtbarkeit.OEFFENTLICH,
        ),
        aktion(
            "a-kreis", KV, AktionsTyp.VERANSTALTUNG, "Kreiskonferenz Wahlkampfplanung", "Rathaus Lichtenberg, Ratssaal",
            Ort(52.5157, 13.4996), 3, 18, 21, 60, sicht = Sichtbarkeit.PARTEIWEIT,
        ),
    ).apply {
        // jeden Samstag Wochenmarkt, die nächsten vier
        val samstag = heute.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
        val ab = ChronoUnit.DAYS.between(heute, samstag)
        repeat(4) { i ->
            add(
                aktion(
                    "a-markt-$i", OV, AktionsTyp.INFOSTAND, "Wochenmarkt Roedeliusplatz", "Roedeliusplatz, vor der Kirche",
                    Ort(52.5193, 13.4824), ab + i * 7, 9, 12, 3, sicht = Sichtbarkeit.OEFFENTLICH, serie = "serie-markt",
                ),
            )
        }
    }

    val teilnahmen = mutableListOf(
        Teilnahme("a-infostand-s1", HELGA, "ANGEMELDET"),
        Teilnahme("a-infostand-s1", MEHMET, "ANGEMELDET"),
        Teilnahme("a-infostand-s2", "gast-1", "ANGEMELDET"),
        Teilnahme("a-haustuer-s1", HELGA, "ANGEMELDET"),
        Teilnahme("a-haustuer-s1", TOM, "ANGEMELDET"),
        Teilnahme("a-verteilen-s1", MEHMET, "ANGEMELDET"),
        Teilnahme("a-gestern-s1", HELGA, "ANGEMELDET"),
        Teilnahme("a-gestern-s1", TOM, "ANGEMELDET"),
        Teilnahme("a-gestern-s1", MEHMET, "ANGEMELDET"),
        Teilnahme("a-plakate-s1", TOM, "ANGEMELDET"),
        Teilnahme("a-karlshorst-s1", LEA, "ANGEMELDET"),
    )

    /** wer zu spät kommt, landet auf der Warteliste und rückt nach, wenn jemand absagt */
    fun anmelden(schicht: String, person: String) {
        if (teilnahmen.any { it.schicht == schicht && it.person == person }) return
        val s = aktionen.flatMap { it.schichten }.first { it.id == schicht }
        val voll = teilnahmen.count { it.schicht == schicht && it.status == "ANGEMELDET" } >= s.plaetze
        teilnahmen += Teilnahme(schicht, person, if (voll) "WARTELISTE" else "ANGEMELDET")
    }

    fun abmelden(schicht: String, person: String) {
        val weg = teilnahmen.firstOrNull { it.schicht == schicht && it.person == person } ?: return
        teilnahmen -= weg
        if (weg.status == "ANGEMELDET") {
            teilnahmen.firstOrNull { it.schicht == schicht && it.status == "WARTELISTE" }?.status = "ANGEMELDET"
        }
    }

    val genehmigungen = mutableMapOf(
        "a-infostand" to Genehmigung("Bezirksamt Lichtenberg, Straßen- und Grünflächenamt", "SGA-2-0417", "GENEHMIGT", heute.toString()),
        "a-karlshorst" to Genehmigung("Bezirksamt Lichtenberg, Straßen- und Grünflächenamt", null, "BEANTRAGT"),
    )

    val striche = mutableMapOf(
        "a-gestern" to Strichliste(gespraeche = 18, flyer = 150, unterstuetzende = 2),
        "a-infostand" to Strichliste(gespraeche = 4, flyer = 35),
    )

    val nachbereitungen = mutableMapOf<String, Nachbereitung>()

    // --- Plakate

    val motive = listOf(
        Motiv("motiv-a", "Motiv A", "Gesicht Wahlkreis"),
        Motiv("motiv-b", "Motiv B", "Mieten", ersetztDurch = "motiv-c"),
        Motiv("motiv-c", "Motiv C", "Wählen gehen"),
    )

    val plakate: MutableList<Plakat> = Random(7).let { r ->
        val jetzt = Instant.now()
        (1..120).map { i ->
            val gesetzt = jetzt.minus((i * 5).toLong(), ChronoUnit.HOURS)
            Plakat(
                id = "plakat-$i",
                nummer = i.toLong(),
                gliederungId = OV,
                motivId = motive[i % 3].id,
                format = if (i % 10 == 0) Format.A0 else Format.A1,
                traeger = listOf(Traeger.LATERNE, Traeger.LATERNE, Traeger.BAUM, Traeger.ZAUN)[i % 4],
                lat = 52.505 + (r.nextDouble() - 0.5) * 0.03,
                lon = 13.49 + (r.nextDouble() - 0.5) * 0.06,
                status = when {
                    i % 23 == 0 -> PlakatStatus.BESCHAEDIGT
                    i % 41 == 0 -> PlakatStatus.ENTWENDET
                    else -> PlakatStatus.HAENGT
                },
                gesetztAm = gesetzt,
                statusAm = gesetzt,
                gesetztVonName = listOf("Mehmet Yılmaz", "Tom Becker", "Helga Meier")[i % 3],
            )
        }.toMutableList()
    }

    fun naechsteNummer() = (plakate.maxOfOrNull { it.nummer } ?: 0) + 1

    fun motivtausch(): List<Motivtausch> {
        val betroffen = plakate.count { it.motivId == "motiv-b" && it.status == PlakatStatus.HAENGT }
        return listOf(Motivtausch("Motiv B", "Motiv C", heute.plusDays(10).toString(), betroffen))
    }

    // --- Haustür

    val kampagnen = listOf(
        Kampagne(
            "kampagne-wohnen", "Bezahlbar wohnen", "3 Fragen vom Landesverband, 1 Zusatzfrage von eurer Abteilung",
            heute.plusDays(30).toString(),
            listOf(
                Frage(
                    "thema", "Welches Thema ist hier im Kiez gerade am wichtigsten?",
                    listOf("Mieten und Wohnen", "Bus, Bahn, Radwege", "Kitas und Schulen", "Sicherheit", "Etwas anderes"),
                ),
                Frage("miete", "Ist Ihre Miete in den letzten zwei Jahren gestiegen?", listOf("Ja, deutlich", "Ja, etwas", "Nein", "Keine Angabe")),
                Frage("waehlen", "Wissen Sie schon, ob Sie wählen gehen?", listOf("Ja", "Vielleicht", "Nein", "Keine Angabe")),
                Frage("abt-bahnhof", "Kennen Sie die Pläne für den Bahnhof Rummelsburg?", listOf("Ja", "Nein"), vonAbteilung = true),
            ),
        ),
    )

    val routen = mutableListOf(
        Route(
            "route-3", "Route 3 · Kaskelkiez", "kampagne-wohnen",
            (1..12).map { n ->
                val k = if (n % 3 == 0) 6 else 3
                val t = Tuer("tuer-3-$n", "Kaskelstr.", (n * 2).toString(), k, 52.5002, 13.4768 + n * 0.0003, n)
                // die ersten drei Häuser waren Helga und Tom schon
                when (n) {
                    1 -> t.copy(geoeffnet = 0, am = um(-1, 15))
                    2 -> t.copy(geoeffnet = 2, gespraeche = 1, keinInteresse = 1, am = um(-1, 15, 10))
                    3 -> t.copy(geoeffnet = 3, gespraeche = 2, material = 1, am = um(-1, 15, 25))
                    else -> t
                }
            },
        ),
        Route(
            "route-4", "Route 4 · Türrschmidtstraße", "kampagne-wohnen",
            (1..10).map { n ->
                Tuer("tuer-4-$n", "Türrschmidtstr.", (n * 2 - 1).toString(), if (n % 4 == 0) 8 else 4, 52.5012 + n * 0.0002, 13.4735, n)
            },
        ),
    )

    val teams = mapOf("route-3" to listOf("Helga Meier", "Tom Becker"), "route-4" to emptyList<String>())

    val antworten = mutableMapOf<String, Map<String, String>>()

    val leitfaden = Leitfaden(
        einstieg = "Guten Tag, ich bin von der SPD hier aus dem Kiez. Haben Sie zwei Minuten?",
        kernbotschaft = "Wir wollen, dass die Mieten hier im Kiez bezahlbar bleiben.",
        einwaende = listOf(
            Einwand("Ihr seid doch alle gleich.", "Das hören wir oft. Sagen Sie mir, was Sie hier im Kiez stört, ich nehme es mit."),
            Einwand("Keine Zeit.", "Kein Problem, ich lasse Ihnen einen Flyer da."),
            Einwand("Ich wähle nicht.", "Darf ich fragen, warum? Wir hören auch zu, wenn Sie nicht unsere Partei wählen."),
        ),
        unangenehm = "Bei Beleidigungen freundlich verabschieden und gehen. Nichts diskutieren, Tür im Ergebnis als „Kein Interesse“ eintragen.",
        stand = heute.minusDays(4).toString(),
    )

    // --- Anliegen

    val anliegen = mutableListOf(
        Anliegen(
            "anliegen-1", 300, "HAUSTUER", "Wohnen", "Hausverwaltung reagiert seit Monaten nicht auf Schimmel im Treppenhaus.",
            "1104", "NEU", erstellt = um(-2, 15, 20), verlauf = listOf(Schritt("NEU", null, um(-2, 15, 20))),
        ),
        Anliegen(
            "anliegen-2", 301, "INFOSTAND", "Bus und Bahn", "Aufzug am S-Bahnhof Nöldnerplatz ist schon wieder kaputt.",
            "1102", "WEITERGELEITET", zustaendig = "Fraktion", stelle = Stelle.FRAKTION, frist = heute.plusDays(9).toString(),
            antwortGewuenscht = true, erstellt = um(-5, 11, 0),
            verlauf = listOf(Schritt("NEU", null, um(-5, 11, 0)), Schritt("WEITERGELEITET", "an Fraktion", um(-4, 9, 30))),
        ),
        Anliegen(
            "anliegen-3", 302, "VERANSTALTUNG", "Kita und Schule", "Zu wenige Kitaplätze in Karlshorst, Wartezeit über ein Jahr.",
            null, "NEU", erstellt = um(-1, 19, 45), verlauf = listOf(Schritt("NEU", null, um(-1, 19, 45))),
        ),
    )

    // --- Material, frei und ausgeliehen rechnet gegenstaende() aus

    val lager = mutableListOf(
        Gegenstand("pavillon", "Pavillon 3×3 m, rot", "LEIHE", 2, 2, lagerort = "Geschäftsstelle, Keller"),
        Gegenstand("tisch", "Klapptisch", "LEIHE", 3, 3, lagerort = "Geschäftsstelle, Keller"),
        Gegenstand("sonnenschirm", "Sonnenschirm", "LEIHE", 1, 1, lagerort = "bei Helga"),
        Gegenstand("flyer", "Flyer „Bezahlbar wohnen“", "VERBRAUCH", 180, 180, lagerort = "Geschäftsstelle"),
        Gegenstand("kulis", "Kugelschreiber", "VERBRAUCH", 400, 400, lagerort = "Geschäftsstelle"),
    )

    val ausleihen = mutableListOf(
        Ausgeliehen("ausleihe-1", HELGA, "Helga Meier", "a-infostand", 1, um(0, 15)),
        Ausgeliehen("ausleihe-2", HELGA, "Helga Meier", "a-infostand", 1, um(0, 15)),
    )

    val gegenstandVon = mutableMapOf("ausleihe-1" to "pavillon", "ausleihe-2" to "tisch")

    fun gegenstaende() = lager.map { g ->
        val weg = ausleihen.filter { gegenstandVon[it.id] == g.id }
        if (g.art == "VERBRAUCH") {
            g.copy(frei = g.anzahl, knapp = g.anzahl < 200)
        } else {
            g.copy(frei = g.anzahl - weg.sumOf { it.anzahl }, ausgeliehen = weg)
        }
    }

    // --- Benachrichtigungen

    val nachrichten = listOf(
        Nachricht(
            "nachricht-1", "Infostand Nöldnerplatz braucht noch Leute",
            "Zweite Schicht ab 12 Uhr ist erst mit einer Person besetzt.", "a-infostand", Instant.now().minus(40, ChronoUnit.MINUTES),
        ),
    )

    val gelesen = mutableSetOf<Pair<String, String>>()

    val einstellungen = mutableMapOf<String, BenachrichtigungEinstellung>()

    // --- Standorte, wie R__demo_orte

    val bewertungen = mutableListOf(
        Bewertung(OV, "Nöldnerplatz, Ausgang S-Bahn", 52.5034, 13.4851, OrtTyp.INFOSTAND, 5, setOf(Grund.LAUFKUNDSCHAFT, Grund.WETTERSCHUTZ)) to um(-20, 10, 30),
        Bewertung(OV, "Nöldnerplatz, Ausgang S-Bahn", 52.5035, 13.4853, OrtTyp.INFOSTAND, 4, setOf(Grund.LAUFKUNDSCHAFT)) to um(-9, 11, 15),
        Bewertung(OV, "U-Bhf. Friedrichsfelde, Ausgang Schloßstr.", 52.5057, 13.5128, OrtTyp.INFOSTAND, 4, setOf(Grund.STROM)) to um(-14, 9, 45),
        Bewertung(OV, "Kaskelkiez, Kreuzung Türrschmidtstr.", 52.5021, 13.4741, OrtTyp.VERTEILEN, 3, setOf(Grund.KONFLIKTE)) to um(-6, 16, 20),
        Bewertung(
            OV, "Kaskelkiez, Kreuzung Türrschmidtstr.", 52.5021, 13.4741, OrtTyp.INFOSTAND, 2,
            setOf(Grund.KONFLIKTE, Grund.GENEHMIGUNG_SCHWIERIG),
        ) to um(-3, 11, 0),
    )
}

private const val HELGA = "2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01"
private const val MEHMET = "7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02"
private const val TOM = "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05"
private const val LEA = "9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04"
