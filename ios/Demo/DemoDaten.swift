import Foundation

struct Teilnahme: Sendable {
    let schicht: String
    let person: String
    var status: String
}

/// Startbestand der Demo, wie DemoDaten.kt. Alle Zeiten hängen am heutigen Tag, damit „Heute“ nie leer ist.
struct DemoDaten: Sendable {
    let heute: Date

    var aktionen: [Aktion] = []
    var teilnahmen: [Teilnahme] = []
    var genehmigungen: [String: Genehmigung] = [:]
    var striche: [String: Strichliste] = [:]
    var nachbereitungen: [String: Nachbereitung] = [:]
    var motive: [Motiv] = []
    var plakate: [Plakat] = []
    var kampagnen: [Kampagne] = []
    var routen: [Route] = []
    var teams: [String: [String]] = [:]
    var antworten: [String: [String: String]] = [:]
    var leitfaden: Leitfaden
    var anliegen: [Anliegen] = []
    var lager: [Gegenstand] = []
    var ausleihen: [Ausgeliehen] = []
    var gegenstandVon: [String: String] = [:]
    var nachrichten: [Nachricht] = []
    var gelesen: Set<String> = []
    var einstellungen: [String: BenachrichtigungEinstellung] = [:]
    var bewertungen: [(Bewertung, Date)] = []

    init(heute: Date = .now) {
        let k = Zeit.kalender
        let start = k.startOfDay(for: heute)
        self.heute = start

        func um(_ tag: Int, _ stunde: Int, _ minute: Int = 0) -> Date {
            let t = k.date(byAdding: .day, value: tag, to: start)!
            return k.date(bySettingHour: stunde, minute: minute, second: 0, of: t)!
        }

        func aktion(
            _ id: String, _ g: String, _ typ: AktionsTyp, _ titel: String, _ ortText: String, _ ort: Ort,
            _ tag: Int, _ von: Int, _ bis: Int, _ plaetze: Int, teile: Int = 1, sicht: Sichtbarkeit = .GLIEDERUNG,
            treffpunkt: String? = nil, material: String? = nil, serie: String? = nil
        ) -> Aktion {
            let laenge = (bis - von) * 60 / teile
            let schichten = (0..<teile).map { i in
                let b = um(tag, von).addingTimeInterval(Double(i * laenge * 60))
                return Schicht(id: "\(id)-s\(i + 1)", beginn: b, ende: b.addingTimeInterval(Double(laenge * 60)), plaetze: plaetze)
            }
            return Aktion(
                id: id, gliederungId: g, typ: typ, titel: titel, ortText: ortText, ort: ort,
                beginn: um(tag, von), ende: um(tag, bis), treffpunkt: treffpunkt, personenBenoetigt: plaetze * teile,
                material: material, sichtbarkeit: sicht, schichten: schichten, serieId: serie
            )
        }

        let ov = DemoIds.ov
        aktionen = [
            aktion("a-infostand", ov, .INFOSTAND, "Infostand Nöldnerplatz", "Nöldnerplatz, Ausgang S-Bahn",
                   Ort(lat: 52.5034, lon: 13.4851), 0, 10, 14, 3, teile: 2, sicht: .OEFFENTLICH,
                   treffpunkt: "Am Zeitungskiosk", material: "Pavillon, Tisch, 300 Flyer"),
            aktion("a-haustuer", ov, .HAUSTUER, "Haustür Kaskelkiez", "Kaskelstr. / Türrschmidtstr.",
                   Ort(lat: 52.5021, lon: 13.4741), 0, 14, 17, 6, treffpunkt: "Vor dem Späti Kaskelstr. 20"),
            aktion("a-verteilen", ov, .VERTEILEN, "Flyer U-Bhf. Tierpark", "U-Bhf. Tierpark, Ausgang Am Tierpark",
                   Ort(lat: 52.4975, lon: 13.5232), 0, 7, 9, 4),
            aktion("a-plakate", ov, .PLAKATE, "Plakate Rummelsburg", "Hauptstraße bis Rummelsburger Bucht",
                   Ort(lat: 52.4980, lon: 13.4930), 1, 16, 19, 4, treffpunkt: "Lager in der Geschäftsstelle",
                   material: "40 Plakate A1, Kabelbinder"),
            aktion("a-versammlung", ov, .VERANSTALTUNG, "Mitgliederversammlung", "Kiezladen Weitlingstr. 22",
                   Ort(lat: 52.5079, lon: 13.4893), 5, 19, 21, 30),
            aktion("a-gestern", ov, .INFOSTAND, "Infostand Bahnhof Lichtenberg", "Weitlingstr., vor dem Bahnhof",
                   Ort(lat: 52.5101, lon: 13.4977), -1, 10, 13, 3),
            aktion("a-karlshorst", DemoIds.karlshorst, .INFOSTAND, "Infostand Treskowallee", "Treskowallee, S-Bhf. Karlshorst",
                   Ort(lat: 52.4808, lon: 13.5263), 0, 15, 18, 3, sicht: .OEFFENTLICH),
            aktion("a-kreis", DemoIds.kv, .VERANSTALTUNG, "Kreiskonferenz Wahlkampfplanung", "Rathaus Lichtenberg, Ratssaal",
                   Ort(lat: 52.5157, lon: 13.4996), 3, 18, 21, 60, sicht: .PARTEIWEIT),
        ]
        // jeden Samstag Wochenmarkt, die nächsten vier
        let wochentag = k.component(.weekday, from: start)
        let bisSamstag = (7 - wochentag + 7) % 7
        for i in 0..<4 {
            aktionen.append(aktion("a-markt-\(i)", ov, .INFOSTAND, "Wochenmarkt Roedeliusplatz", "Roedeliusplatz, vor der Kirche",
                                   Ort(lat: 52.5193, lon: 13.4824), bisSamstag + i * 7, 9, 12, 3, sicht: .OEFFENTLICH, serie: "serie-markt"))
        }

        teilnahmen = [
            ("a-infostand-s1", DemoIds.helga), ("a-infostand-s1", DemoIds.mehmet), ("a-infostand-s2", "gast-1"),
            ("a-haustuer-s1", DemoIds.helga), ("a-haustuer-s1", DemoIds.tom), ("a-verteilen-s1", DemoIds.mehmet),
            ("a-gestern-s1", DemoIds.helga), ("a-gestern-s1", DemoIds.tom), ("a-gestern-s1", DemoIds.mehmet),
            ("a-plakate-s1", DemoIds.tom), ("a-karlshorst-s1", DemoIds.lea),
        ].map { Teilnahme(schicht: $0.0, person: $0.1, status: "ANGEMELDET") }

        let amt = "Bezirksamt Lichtenberg, Straßen- und Grünflächenamt"
        genehmigungen = [
            "a-infostand": Genehmigung(behoerde: amt, aktenzeichen: "SGA-2-0417", status: "GENEHMIGT", bis: Zeit.tagText(start)),
            "a-karlshorst": Genehmigung(behoerde: amt, aktenzeichen: nil, status: "BEANTRAGT", bis: nil),
        ]
        striche = [
            "a-gestern": Strichliste(gespraeche: 18, flyer: 150, unterstuetzende: 2),
            "a-infostand": Strichliste(gespraeche: 4, flyer: 35),
        ]

        leitfaden = Leitfaden(
            einstieg: "Guten Tag, ich bin von der SPD hier aus dem Kiez. Haben Sie zwei Minuten?",
            kernbotschaft: "Wir wollen, dass die Mieten hier im Kiez bezahlbar bleiben.",
            einwaende: [
                Einwand(satz: "Ihr seid doch alle gleich.", antwort: "Das hören wir oft. Sagen Sie mir, was Sie hier im Kiez stört, ich nehme es mit."),
                Einwand(satz: "Keine Zeit.", antwort: "Kein Problem, ich lasse Ihnen einen Flyer da."),
                Einwand(satz: "Ich wähle nicht.", antwort: "Darf ich fragen, warum? Wir hören auch zu, wenn Sie nicht unsere Partei wählen."),
            ],
            unangenehm: "Bei Beleidigungen freundlich verabschieden und gehen. Nichts diskutieren, Tür im Ergebnis als „Kein Interesse“ eintragen.",
            stand: Zeit.tagText(k.date(byAdding: .day, value: -4, to: start)!)
        )

        motive = [
            Motiv(id: "motiv-a", name: "Motiv A", beschreibung: "Gesicht Wahlkreis"),
            Motiv(id: "motiv-b", name: "Motiv B", beschreibung: "Mieten", ersetztDurch: "motiv-c"),
            Motiv(id: "motiv-c", name: "Motiv C", beschreibung: "Wählen gehen"),
        ]
        var zufall = Zufall(saat: 7)
        let namen = ["Mehmet Yılmaz", "Tom Becker", "Helga Meier"]
        let traeger: [Traeger] = [.LATERNE, .LATERNE, .BAUM, .ZAUN]
        plakate = (1...120).map { i in
            let gesetzt = heute.addingTimeInterval(-Double(i * 5 * 3600))
            let status: PlakatStatus = i % 23 == 0 ? .BESCHAEDIGT : (i % 41 == 0 ? .ENTWENDET : .HAENGT)
            return Plakat(
                id: "plakat-\(i)", nummer: i, gliederungId: ov, motivId: motive[i % 3].id,
                format: i % 10 == 0 ? .A0 : .A1, traeger: traeger[i % 4],
                lat: 52.505 + (zufall.naechste() - 0.5) * 0.03, lon: 13.49 + (zufall.naechste() - 0.5) * 0.06,
                status: status, gesetztAm: gesetzt, statusAm: gesetzt, gesetztVonName: namen[i % 3]
            )
        }

        kampagnen = [
            Kampagne(
                id: "kampagne-wohnen", titel: "Bezahlbar wohnen",
                beschreibung: "3 Fragen vom Landesverband, 1 Zusatzfrage von eurer Abteilung",
                bis: Zeit.tagText(k.date(byAdding: .day, value: 30, to: start)!),
                fragen: [
                    Frage(id: "thema", text: "Welches Thema ist hier im Kiez gerade am wichtigsten?",
                          antworten: ["Mieten und Wohnen", "Bus, Bahn, Radwege", "Kitas und Schulen", "Sicherheit", "Etwas anderes"]),
                    Frage(id: "miete", text: "Ist Ihre Miete in den letzten zwei Jahren gestiegen?",
                          antworten: ["Ja, deutlich", "Ja, etwas", "Nein", "Keine Angabe"]),
                    Frage(id: "waehlen", text: "Wissen Sie schon, ob Sie wählen gehen?", antworten: ["Ja", "Vielleicht", "Nein", "Keine Angabe"]),
                    Frage(id: "abt-bahnhof", text: "Kennen Sie die Pläne für den Bahnhof Rummelsburg?", antworten: ["Ja", "Nein"], vonAbteilung: true),
                ]
            ),
        ]

        routen = [
            Route(id: "route-3", name: "Route 3 · Kaskelkiez", kampagneId: "kampagne-wohnen", tueren: (1...12).map { n in
                var t = Tuer(id: "tuer-3-\(n)", strasse: "Kaskelstr.", hausnr: "\(n * 2)", klingeln: n % 3 == 0 ? 6 : 3,
                             lat: 52.5002, lon: 13.4768 + Double(n) * 0.0003, reihenfolge: n)
                // die ersten drei Häuser waren Helga und Tom schon
                switch n {
                case 1: t.geoeffnet = 0; t.am = um(-1, 15)
                case 2: t.geoeffnet = 2; t.gespraeche = 1; t.keinInteresse = 1; t.am = um(-1, 15, 10)
                case 3: t.geoeffnet = 3; t.gespraeche = 2; t.material = 1; t.am = um(-1, 15, 25)
                default: break
                }
                return t
            }),
            Route(id: "route-4", name: "Route 4 · Türrschmidtstraße", kampagneId: "kampagne-wohnen", tueren: (1...10).map { n in
                Tuer(id: "tuer-4-\(n)", strasse: "Türrschmidtstr.", hausnr: "\(n * 2 - 1)", klingeln: n % 4 == 0 ? 8 : 4,
                     lat: 52.5012 + Double(n) * 0.0002, lon: 13.4735, reihenfolge: n)
            }),
        ]
        teams = ["route-3": ["Helga Meier", "Tom Becker"], "route-4": []]

        anliegen = [
            Anliegen(id: "anliegen-1", nummer: 300, quelle: "HAUSTUER", thema: "Wohnen",
                     text: "Hausverwaltung reagiert seit Monaten nicht auf Schimmel im Treppenhaus.",
                     stimmbezirk: "1104", status: "NEU", erstellt: um(-2, 15, 20), verlauf: [Schritt(status: "NEU", am: um(-2, 15, 20))]),
            Anliegen(id: "anliegen-2", nummer: 301, quelle: "INFOSTAND", thema: "Bus und Bahn",
                     text: "Aufzug am S-Bahnhof Nöldnerplatz ist schon wieder kaputt.",
                     stimmbezirk: "1102", status: "WEITERGELEITET", zustaendig: "Fraktion", stelle: .FRAKTION,
                     frist: Zeit.tagText(k.date(byAdding: .day, value: 9, to: start)!), antwortGewuenscht: true, erstellt: um(-5, 11),
                     verlauf: [Schritt(status: "NEU", am: um(-5, 11)), Schritt(status: "WEITERGELEITET", text: "an Fraktion", am: um(-4, 9, 30))]),
            Anliegen(id: "anliegen-3", nummer: 302, quelle: "VERANSTALTUNG", thema: "Kita und Schule",
                     text: "Zu wenige Kitaplätze in Karlshorst, Wartezeit über ein Jahr.",
                     status: "NEU", erstellt: um(-1, 19, 45), verlauf: [Schritt(status: "NEU", am: um(-1, 19, 45))]),
        ]

        lager = [
            Gegenstand(id: "pavillon", name: "Pavillon 3×3 m, rot", art: "LEIHE", anzahl: 2, frei: 2, lagerort: "Geschäftsstelle, Keller"),
            Gegenstand(id: "tisch", name: "Klapptisch", art: "LEIHE", anzahl: 3, frei: 3, lagerort: "Geschäftsstelle, Keller"),
            Gegenstand(id: "sonnenschirm", name: "Sonnenschirm", art: "LEIHE", anzahl: 1, frei: 1, lagerort: "bei Helga"),
            Gegenstand(id: "flyer", name: "Flyer „Bezahlbar wohnen“", art: "VERBRAUCH", anzahl: 180, frei: 180, lagerort: "Geschäftsstelle"),
            Gegenstand(id: "kulis", name: "Kugelschreiber", art: "VERBRAUCH", anzahl: 400, frei: 400, lagerort: "Geschäftsstelle"),
        ]
        ausleihen = [
            Ausgeliehen(id: "ausleihe-1", personId: DemoIds.helga, name: "Helga Meier", aktionId: "a-infostand", anzahl: 1, bis: um(0, 15)),
            Ausgeliehen(id: "ausleihe-2", personId: DemoIds.helga, name: "Helga Meier", aktionId: "a-infostand", anzahl: 1, bis: um(0, 15)),
        ]
        gegenstandVon = ["ausleihe-1": "pavillon", "ausleihe-2": "tisch"]

        nachrichten = [
            Nachricht(id: "nachricht-1", titel: "Infostand Nöldnerplatz braucht noch Leute",
                      text: "Zweite Schicht ab 12 Uhr ist erst mit einer Person besetzt.", aktionId: "a-infostand",
                      erstellt: heute.addingTimeInterval(-40 * 60)),
        ]

        bewertungen = [
            (Bewertung(gliederungId: ov, name: "Nöldnerplatz, Ausgang S-Bahn", lat: 52.5034, lon: 13.4851, typ: .INFOSTAND, sterne: 5,
                       gruende: [.LAUFKUNDSCHAFT, .WETTERSCHUTZ]), um(-20, 10, 30)),
            (Bewertung(gliederungId: ov, name: "Nöldnerplatz, Ausgang S-Bahn", lat: 52.5035, lon: 13.4853, typ: .INFOSTAND, sterne: 4,
                       gruende: [.LAUFKUNDSCHAFT]), um(-9, 11, 15)),
            (Bewertung(gliederungId: ov, name: "U-Bhf. Friedrichsfelde, Ausgang Schloßstr.", lat: 52.5057, lon: 13.5128, typ: .INFOSTAND,
                       sterne: 4, gruende: [.STROM]), um(-14, 9, 45)),
            (Bewertung(gliederungId: ov, name: "Kaskelkiez, Kreuzung Türrschmidtstr.", lat: 52.5021, lon: 13.4741, typ: .VERTEILEN,
                       sterne: 3, gruende: [.KONFLIKTE]), um(-6, 16, 20)),
            (Bewertung(gliederungId: ov, name: "Kaskelkiez, Kreuzung Türrschmidtstr.", lat: 52.5021, lon: 13.4741, typ: .INFOSTAND,
                       sterne: 2, gruende: [.KONFLIKTE, .GENEHMIGUNG_SCHWIERIG]), um(-3, 11)),
        ]
    }

    /// wer zu spät kommt, landet auf der Warteliste und rückt nach, wenn jemand absagt
    mutating func anmelden(_ schicht: String, _ person: String) {
        if teilnahmen.contains(where: { $0.schicht == schicht && $0.person == person }) { return }
        guard let s = aktionen.flatMap(\.schichten).first(where: { $0.id == schicht }) else { return }
        let voll = teilnahmen.filter { $0.schicht == schicht && $0.status == "ANGEMELDET" }.count >= s.plaetze
        teilnahmen.append(Teilnahme(schicht: schicht, person: person, status: voll ? "WARTELISTE" : "ANGEMELDET"))
    }

    mutating func abmelden(_ schicht: String, _ person: String) {
        guard let i = teilnahmen.firstIndex(where: { $0.schicht == schicht && $0.person == person }) else { return }
        let weg = teilnahmen.remove(at: i)
        if weg.status == "ANGEMELDET", let n = teilnahmen.firstIndex(where: { $0.schicht == schicht && $0.status == "WARTELISTE" }) {
            teilnahmen[n].status = "ANGEMELDET"
        }
    }

    func naechsteNummer() -> Int { (plakate.map(\.nummer).max() ?? 0) + 1 }

    func motivtausch() -> [Motivtausch] {
        let betroffen = plakate.filter { $0.motivId == "motiv-b" && $0.status == .HAENGT }.count
        let ab = Zeit.kalender.date(byAdding: .day, value: 10, to: heute)!
        return [Motivtausch(alt: "Motiv B", neu: "Motiv C", ab: Zeit.tagText(ab), betroffen: betroffen)]
    }

    /// frei und ausgeliehen rechnet der Server aus, hier genauso
    func gegenstaende() -> [Gegenstand] {
        lager.map { g in
            var n = g
            let weg = ausleihen.filter { gegenstandVon[$0.id] == g.id }
            if g.verbrauch {
                n.frei = g.anzahl
                n.knapp = g.anzahl < 200
            } else {
                n.frei = g.anzahl - weg.reduce(0) { $0 + $1.anzahl }
                n.ausgeliehen = weg
            }
            return n
        }
    }
}

/// immer dieselben Plakat-Standorte, damit die Demo nicht bei jedem Start anders aussieht
struct Zufall: Sendable {
    private var stand: UInt64

    init(saat: UInt64) { stand = saat &* 0x9E37_79B9_7F4A_7C15 }

    /// gleichverteilt zwischen 0 und 1
    mutating func naechste() -> Double {
        stand = stand &* 6_364_136_223_846_793_005 &+ 1_442_695_040_888_963_407
        return Double(stand >> 11) / Double(1 << 53)
    }
}
