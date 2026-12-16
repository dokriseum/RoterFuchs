import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

struct Antwort: Sendable {
    let code: Int
    var daten = Data()
    var typ = "application/json"
}

/// Eine Anfrage, so weit der Server sie braucht
struct Anfrage: Sendable {
    let methode: String
    let pfad: [String]
    let parameter: [String: String]
    let body: Data?

    func p(_ name: String) -> String? { parameter[name] }

    init(methode: String, pfad: [String], parameter: [String: String] = [:], body: Data? = nil) {
        self.methode = methode
        self.pfad = pfad
        self.parameter = parameter
        self.body = body
    }

    init(_ r: URLRequest) {
        let url = r.url ?? URL(string: "about:blank")!
        let teile = URLComponents(url: url, resolvingAgainstBaseURL: false)
        var p: [String: String] = [:]
        for q in teile?.queryItems ?? [] { p[q.name] = q.value ?? "" }
        self.init(methode: r.httpMethod ?? "GET", pfad: url.pathComponents.filter { $0 != "/" }, parameter: p, body: r.httpBody)
    }
}

private struct FehlerText: Codable { let fehler: String }

/// Tut so, als wäre er das Backend, wie DemoServer.kt. Alles liegt im Speicher
/// und ist nach einem Neustart der App wieder wie am Anfang. Antwortet nur auf
/// das, was die App wirklich aufruft, und prüft Rechte nur grob.
actor DemoServer {
    private var d: DemoDaten

    init(daten: DemoDaten = DemoDaten()) {
        d = daten
    }

    private func ok<T: Encodable>(_ wert: T, _ code: Int = 200) -> Antwort {
        Antwort(code: code, daten: (try? Json.schreiben(wert)) ?? Data())
    }

    private func leer(_ code: Int = 204) -> Antwort { Antwort(code: code) }

    private func fehler(_ code: Int, _ text: String) -> Antwort { ok(FehlerText(fehler: text), code) }

    private func lesen<T: Decodable>(_ typ: T.Type, _ a: Anfrage) throws -> T {
        try Json.lesen(typ, a.body ?? Data("{}".utf8))
    }

    func bearbeiten(_ a: Anfrage, _ ich: Testkonto?) -> Antwort {
        let p = Array(a.pfad.drop { $0 != "api" }.dropFirst())
        if p.first == "oeffentlich" { return oeffentlich(a, Array(p.dropFirst())) }
        guard let ich else { return fehler(401, "nicht angemeldet") }
        let rest = Array(p.dropFirst())
        let g = a.p("gliederung") ?? DemoIds.ov
        do {
            let antwort: Antwort? = switch p.first {
            case "me": konto(a, rest, ich)
            case "aktionen": try aktionen(a, rest, ich)
            case "plakate": try plakate(a, rest, ich)
            case "haustuer": try haustuer(a, rest)
            case "anliegen": try anliegen(a, rest, ich)
            case "material": try material(a, rest, ich)
            case "nachrichten": nachrichten(rest, ich)
            case "benachrichtigung": mitglied(ich, g) ? reichweite() : fehler(403, "Nur für Mitglieder")
            case "einstellungen": try einstellung(a, ich)
            case "orte": try orte(a, rest, ich)
            case "einladungen": mitglied(ich, g) ? einladung() : fehler(403, "Nur für Mitglieder")
            default: nil
            }
            return antwort ?? fehler(404, "gibt es in der Demo nicht: \(a.methode) /\(a.pfad.joined(separator: "/"))")
        } catch is NichtDa {
            return fehler(404, "nicht gefunden")
        } catch {
            return fehler(400, "kaputte Anfrage")
        }
    }

    private struct NichtDa: Error {}

    // dieselben Rollen wie in den Controllern im Backend
    private func mitglied(_ ich: Testkonto, _ g: String) -> Bool { ich.hatIn(g, "MITGLIED", "KOORDINATION", "KAMPAGNENLEITUNG") }
    private func leitung(_ ich: Testkonto, _ g: String) -> Bool { ich.hatIn(g, "KOORDINATION", "KAMPAGNENLEITUNG") }

    // MARK: Konto

    private struct Export: Encodable {
        struct Person: Encodable { let id: String; let anzeigename: String }
        struct Rolle: Encodable { let gliederung: String; let rolle: String }
        struct Teil: Encodable { let schicht: String; let status: String }
        let person: Person
        let rollen: [Rolle]
        let teilnahmen: [Teil]
        let hinweis = "Offline-Demo, nichts davon liegt auf einem Server"
    }

    private func konto(_ a: Anfrage, _ p: [String], _ ich: Testkonto) -> Antwort? {
        switch (p.first, a.methode) {
        case (nil, "GET"):
            let rollen = ich.rollen.compactMap { r in
                demoGliederung(r.gliederung).map { RollenZuordnung(gliederungId: $0.id, gliederung: $0.name, typ: $0.typ, rolle: r.rolle) }
            }
            return ok(Ich(id: ich.id, name: ich.name, rollen: rollen))
        case (nil, "DELETE"):
            return leer()
        case ("export", _):
            return ok(Export(
                person: .init(id: ich.id, anzeigename: ich.name),
                rollen: ich.rollen.map { .init(gliederung: demoGliederung($0.gliederung)?.name ?? $0.gliederung, rolle: $0.rolle) },
                teilnahmen: d.teilnahmen.filter { $0.person == ich.id }.map { .init(schicht: $0.schicht, status: $0.status) }
            ))
        default:
            return nil
        }
    }

    // MARK: Aktionen

    /// Schichten mit Zahlen und meinem Status, so wie der Server sie rechnet
    private func fertig(_ a: Aktion, _ ich: Testkonto?) -> Aktion {
        var n = a
        n.schichten = a.schichten.map { s in
            var x = s
            let t = d.teilnahmen.filter { $0.schicht == s.id }
            x.angemeldet = t.filter { $0.status == "ANGEMELDET" }.count
            x.warteliste = t.filter { $0.status == "WARTELISTE" }.count
            x.meinStatus = t.first { $0.person == ich?.id }?.status
            return x
        }
        return n
    }

    private func aktion(_ id: String) throws -> Aktion {
        guard let a = d.aktionen.first(where: { $0.id == id }) else { throw NichtDa() }
        return a
    }

    private func aktionen(_ a: Anfrage, _ p: [String], _ ich: Testkonto) throws -> Antwort? {
        if p.isEmpty && a.methode == "GET" {
            let gl = a.p("gliederung") ?? DemoIds.ov
            let g = unterbau(gl)
            let von = a.p("von").flatMap(Json.zeit) ?? d.heute
            let bis = a.p("bis").flatMap(Json.zeit) ?? von.addingTimeInterval(60 * 86_400)
            let darf = mitglied(ich, gl)
            return ok(d.aktionen
                .filter { g.contains($0.gliederungId) && $0.ende >= von && $0.beginn < bis }
                .filter { darf || $0.sichtbarkeit == .OEFFENTLICH }
                .sorted { $0.beginn < $1.beginn }
                .map { fertig($0, ich) })
        }
        switch p.first {
        case "spontan":
            let s = try lesen(Spontanaktion.self, a)
            return mitglied(ich, s.gliederungId) ? spontan(s, ich) : fehler(403, "Nur für Mitglieder")
        case "wahlkreis":
            return wahlkreis(ich)
        default:
            break
        }
        guard let id = p.first else { return nil }
        let rest = Array(p.dropFirst())
        if rest.isEmpty { return ok(fertig(try aktion(id), ich)) }
        if rest.count == 3 && rest[0] == "schichten" && rest[2] == "teilnahme" {
            if a.methode == "DELETE" { d.abmelden(rest[1], ich.id) } else { d.anmelden(rest[1], ich.id) }
            return ok(fertig(try aktion(id), ich))
        }
        switch rest {
        case ["genehmigung"]:
            return d.genehmigungen[id].map { ok($0) } ?? fehler(404, "keine Genehmigung")
        case ["strichliste"]:
            if a.methode == "PATCH" { d.striche[id] = (d.striche[id] ?? Strichliste()) + (try lesen(Strichliste.self, a)) }
            return ok(d.striche[id] ?? Strichliste())
        case ["material"]:
            // wie im Backend: name ist hier der Gegenstand, nicht die Person
            return ok(d.ausleihen.filter { $0.aktionId == id }.map { l in
                var l = l
                if let g = d.lager.first(where: { $0.id == d.gegenstandVon[l.id] }) { l.name = g.name }
                return l
            })
        case ["nachbereitung"]:
            return try nachbereitung(a, try aktion(id))
        default:
            return nil
        }
    }

    private func spontan(_ s: Spontanaktion, _ ich: Testkonto) -> Antwort {
        let titel: [AktionsTyp: String] = [.PLAKATE: "Plakatieren", .VERTEILEN: "Verteilen", .INFOSTAND: "Infostand", .HAUSTUER: "Haustür"]
        let beginn = Date.now.addingTimeInterval(s.inEinerStunde ? 3600 : 0)
        let ende = beginn.addingTimeInterval(7200)
        let id = "spontan-\(UUID().uuidString.lowercased())"
        let schicht = "\(id)-s"
        d.aktionen.append(Aktion(
            id: id, gliederungId: s.gliederungId, typ: s.typ, titel: titel[s.typ] ?? s.typ.text, ortText: s.ortText, ort: s.ort,
            beginn: beginn, ende: ende, spontan: true,
            schichten: [Schicht(id: schicht, beginn: beginn, ende: ende, plaetze: 4)]
        ))
        d.anmelden(schicht, ich.id)
        return ok(fertig(d.aktionen.last!, ich), 201)
    }

    private func wahlkreis(_ ich: Testkonto) -> Antwort {
        guard let g = ich.rollen.first(where: { $0.rolle == "KANDIDIERENDE" })?.gliederung else {
            return fehler(403, "Nur für Kandidierende")
        }
        let von = Zeit.kalender.startOfDay(for: .now)
        let bis = von.addingTimeInterval(86_400)
        let liste = d.aktionen
            .filter { unterbau(g).contains($0.gliederungId) && $0.ende >= von && $0.beginn < bis }
            .sorted { $0.beginn < $1.beginn }
            .map { fertig($0, ich) }
        let name = (demoGliederung(g)?.name ?? "").replacingOccurrences(of: "Kreis ", with: "")
        return ok(Wahlkreis(gliederungId: g, name: name, aktionen: liste))
    }

    private func nachbereitung(_ a: Anfrage, _ aktion: Aktion) throws -> Antwort {
        if a.methode == "PUT" {
            if aktion.ende > .now { return fehler(409, "Die Aktion läuft noch") }
            var n = try lesen(Nachbereitung.self, a)
            n.am = .now
            d.nachbereitungen[aktion.id] = n
        }
        if let n = d.nachbereitungen[aktion.id] { return ok(n) }
        let s = d.striche[aktion.id] ?? Strichliste()
        let dabei = aktion.schichten.reduce(0) { summe, sch in
            summe + d.teilnahmen.filter { $0.schicht == sch.id && $0.status == "ANGEMELDET" }.count
        }
        return ok(Nachbereitung(teilnehmende: dabei, flyer: s.flyer, gespraeche: s.gespraeche))
    }

    private func oeffentlich(_ a: Anfrage, _ p: [String]) -> Antwort {
        switch p.first {
        case "aktionen":
            let g = unterbau(a.p("gliederung") ?? DemoIds.ov)
            let jetzt = Date.now
            return ok(d.aktionen
                .filter { g.contains($0.gliederungId) && $0.sichtbarkeit == .OEFFENTLICH && $0.ende > jetzt }
                .sorted { $0.beginn < $1.beginn }
                .map { var x = fertig($0, nil); x.treffpunkt = nil; return x })
        case "anmeldung":
            // in echt kommt jetzt eine Mail mit Bestätigungslink
            return leer(202)
        default:
            return fehler(404, "gibt es in der Demo nicht")
        }
    }

    // MARK: Plakate

    private func plakate(_ a: Anfrage, _ p: [String], _ ich: Testkonto) throws -> Antwort? {
        let gl = a.p("gliederung") ?? DemoIds.ov
        switch p.first {
        case nil:
            if a.methode == "POST" {
                let n = try lesen(NeuesPlakat.self, a)
                let plakat = Plakat(
                    id: n.id, nummer: d.naechsteNummer(), gliederungId: n.gliederungId, motivId: n.motivId, format: n.format,
                    traeger: n.traeger, lat: n.lat, lon: n.lon, gesetztAm: n.gesetztAm, statusAm: n.gesetztAm, gesetztVonName: ich.name
                )
                d.plakate.removeAll { $0.id == n.id }
                d.plakate.append(plakat)
                return ok(plakat, 201)
            }
            guard ich.hatIn(gl, "MITGLIED", "KOORDINATION", "KAMPAGNENLEITUNG", "UNTERSTUETZER") else {
                return fehler(403, "keine Rolle hier")
            }
            let g = unterbau(gl)
            let vor = a.p("gesetztVor").flatMap(Json.zeit)
            return ok(d.plakate
                .filter { g.contains($0.gliederungId) }
                .filter { m in a.p("motiv").map { $0 == m.motivId } ?? true }
                .filter { vor == nil || $0.gesetztAm < vor! })
        case "motive":
            return ok(d.motive)
        case "abhaengen":
            return abhaengen(a)
        case "uebersicht":
            return uebersicht()
        case "export.csv", "export.geojson":
            guard leitung(ich, gl) else { return fehler(403, "Nur Koordination und Kampagnenleitung") }
            return p.first == "export.csv"
                ? Antwort(code: 200, daten: Data(csv().utf8), typ: "text/csv")
                : Antwort(code: 200, daten: geojson(), typ: "application/geo+json")
        default:
            break
        }
        guard let id = p.first, let i = d.plakate.firstIndex(where: { $0.id == id }) else { throw NichtDa() }
        switch Array(p.dropFirst()) {
        case []:
            return ok(d.plakate[i])
        case ["status"]:
            let s = try lesen(StatusAenderung.self, a)
            d.plakate[i].status = s.status
            d.plakate[i].statusAm = s.am
            return ok(d.plakate[i])
        default:
            return nil
        }
    }

    private func abhaengen(_ a: Anfrage) -> Antwort {
        let start = Ort(lat: a.p("lat").flatMap(Double.init) ?? 52.5065, lon: a.p("lon").flatMap(Double.init) ?? 13.5105)
        var offen = d.plakate.filter { $0.status == .HAENGT || $0.status == .BESCHAEDIGT }
        // einfach immer zum nächsten, für die Demo reicht das
        var route: [Plakat] = []
        var hier = start
        var laenge = 0.0
        while let n = offen.min(by: { meter(hier, Ort(lat: $0.lat, lon: $0.lon)) < meter(hier, Ort(lat: $1.lat, lon: $1.lon)) }) {
            let o = Ort(lat: n.lat, lon: n.lon)
            laenge += meter(hier, o)
            hier = o
            route.append(n)
            offen.removeAll { $0.id == n.id }
        }
        let erster = route.first.map { Int(meter(start, Ort(lat: $0.lat, lon: $0.lon))) }
        let k = Zeit.kalender
        let wahltag = k.date(byAdding: .day, value: -2, to: d.heute)!
        return ok(AbhaengRoute(
            wahltag: Zeit.tagText(wahltag), frist: Zeit.tagText(k.date(byAdding: .day, value: 7, to: wahltag)!),
            gesamt: d.plakate.filter { $0.status != .ENTWENDET }.count,
            abgehaengt: d.plakate.filter { $0.status == .ABGEHAENGT }.count,
            route: route, laengeMeter: Int(laenge), ersterAbstandMeter: erster
        ))
    }

    private func uebersicht() -> Antwort {
        let haengen = d.plakate.filter { $0.status == .HAENGT }.count
        let genutzt = { (f: Format) in self.d.plakate.filter { $0.format == f && $0.status != .ABGEHAENGT }.count }
        return ok(Uebersicht(
            bestellt: 120, haengen: haengen, uebrig: 120 - d.plakate.count,
            kontingente: [
                Kontingent(gliederung: "Friedrichsfelde/Rummelsburg", art: "A1", genutzt: genutzt(.A1), genehmigt: 110),
                Kontingent(gliederung: "Friedrichsfelde/Rummelsburg", art: "A0", genutzt: genutzt(.A0), genehmigt: 15),
            ],
            motivtausch: d.motivtausch()
        ))
    }

    private func csv() -> String {
        var s = "nummer;status;breite;laenge;gesetzt_am\n"
        for p in d.plakate.sorted(by: { $0.nummer < $1.nummer }) {
            s += "\(p.nummer);\(p.status.rawValue);\(p.lat);\(p.lon);\(Json.text(p.gesetztAm))\n"
        }
        return s
    }

    private struct Sammlung: Encodable {
        struct Punkt: Encodable { var type = "Point"; let coordinates: [Double] }
        struct Eigenschaften: Encodable { let nummer: Int; let status: String }
        struct Merkmal: Encodable { var type = "Feature"; let geometry: Punkt; let properties: Eigenschaften }
        var type = "FeatureCollection"
        let features: [Merkmal]
    }

    private func geojson() -> Data {
        let s = Sammlung(features: d.plakate.map {
            .init(geometry: .init(coordinates: [$0.lon, $0.lat]), properties: .init(nummer: $0.nummer, status: $0.status.rawValue))
        })
        return (try? Json.schreiben(s)) ?? Data()
    }

    // MARK: Haustür

    private func haustuer(_ a: Anfrage, _ p: [String]) throws -> Antwort? {
        switch p.count {
        case 1 where p[0] == "kampagnen":
            return ok(d.kampagnen)
        case 3 where p[0] == "kampagnen" && p[2] == "routen":
            return ok(d.routen.filter { $0.kampagneId == p[1] }.map {
                RouteKurz(id: $0.id, name: $0.name, haushalte: $0.haushalte, erledigt: $0.erledigt, team: d.teams[$0.id] ?? [])
            })
        case 3 where p[0] == "kampagnen" && p[2] == "leitfaden":
            return ok(d.leitfaden)
        case 2 where p[0] == "routen":
            guard let r = d.routen.first(where: { $0.id == p[1] }) else { throw NichtDa() }
            return ok(r)
        case 3 where p[0] == "tueren" && p[2] == "besuch":
            let b = try lesen(Besuch.self, a)
            guard (0...b.klingeln).contains(b.geoeffnet), b.tueren.count == b.geoeffnet else {
                return fehler(400, "Zahlen passen nicht zusammen")
            }
            guard let ri = d.routen.firstIndex(where: { $0.tueren.contains { $0.id == p[1] } }) else { throw NichtDa() }
            d.routen[ri].tueren = d.routen[ri].tueren.map { $0.id == p[1] ? $0.nach(b) : $0 }
            d.antworten[p[1]] = b.tueren.reduce(into: [:]) { s, t in s.merge(t.antworten) { _, neu in neu } }
            return leer(201)
        default:
            return nil
        }
    }

    // MARK: Anliegen

    private static let fachreferat = [
        "Wohnen": "Bauen und Wohnen", "Bus und Bahn": "Verkehr", "Kita und Schule": "Bildung",
        "Sicherheit": "Innen und Recht", "Sauberkeit": "Umwelt",
    ]

    private func anliegen(_ a: Anfrage, _ p: [String], _ ich: Testkonto) throws -> Antwort? {
        if p.isEmpty {
            if a.methode == "POST" {
                let n = try lesen(NeuesAnliegen.self, a)
                let jetzt = Date.now
                let neu = Anliegen(
                    id: "anliegen-\(UUID().uuidString.lowercased())", nummer: (d.anliegen.map(\.nummer).max() ?? 299) + 1,
                    quelle: n.quelle, thema: n.thema, text: n.text, stimmbezirk: "Stimmbezirk 0\(Int.random(in: 1...9))", status: "NEU",
                    antwortGewuenscht: n.kontakt != nil, erstellt: jetzt, verlauf: [Schritt(status: "NEU", am: jetzt)]
                )
                d.anliegen.append(neu)
                return ok(neu, 201)
            }
            guard leitung(ich, a.p("gliederung") ?? DemoIds.ov) else { return fehler(403, "Nur Koordination und Kampagnenleitung") }
            return ok(d.anliegen.sorted { $0.erstellt > $1.erstellt })
        }
        guard let i = d.anliegen.firstIndex(where: { $0.id == p[0] }) else { throw NichtDa() }
        let alt = d.anliegen[i]
        switch Array(p.dropFirst()) {
        case []:
            return ok(alt)
        case ["stellen"]:
            return ok([
                Zustaendig(stelle: .ABTEILUNG, name: demoGliederung(DemoIds.ov)!.name, beschreibung: "Abteilung"),
                Zustaendig(stelle: .KANDIDIERENDE, name: "Kandidierende im Wahlkreis", beschreibung: "Wahlkreis Lichtenberg"),
                Zustaendig(stelle: .FRAKTION, name: "Fraktion", beschreibung: "BVV Lichtenberg"),
                Zustaendig(stelle: .FACHREFERAT, name: "Fachreferat Parteivorstand", beschreibung: Self.fachreferat[alt.thema] ?? "Allgemeines"),
            ])
        case ["weiterleiten"]:
            if alt.status == "BEANTWORTET" { return fehler(409, "schon beantwortet") }
            let an = try lesen(Zustaendig.self, a)
            var neu = alt
            neu.status = "WEITERGELEITET"
            neu.zustaendig = an.name
            neu.stelle = an.stelle
            neu.frist = Zeit.tagText(Zeit.kalender.date(byAdding: .day, value: 14, to: .now)!)
            neu.verlauf.append(Schritt(status: "WEITERGELEITET", text: "an \(an.name)", am: .now))
            d.anliegen[i] = neu
            return ok(neu)
        case ["status"]:
            let s = try lesen(NeuerStatus.self, a)
            var neu = alt
            neu.status = s.status
            if s.status == "BEANTWORTET" { neu.frist = nil }
            neu.verlauf.append(Schritt(status: s.status, text: s.text, am: .now))
            d.anliegen[i] = neu
            return ok(neu)
        default:
            return nil
        }
    }

    // MARK: Material

    private func material(_ a: Anfrage, _ p: [String], _ ich: Testkonto) throws -> Antwort? {
        if p.isEmpty { return ok(d.gegenstaende()) }
        if p.count == 2 && p[1] == "ausleihen" {
            let l = try lesen(Ausleihen.self, a)
            guard let gi = d.lager.firstIndex(where: { $0.id == p[0] }) else { throw NichtDa() }
            if d.lager[gi].verbrauch { d.lager[gi].anzahl = max(d.lager[gi].anzahl - l.anzahl, 0) }
            let neu = Ausgeliehen(id: "ausleihe-\(UUID().uuidString.lowercased())", personId: ich.id, name: ich.name,
                                  aktionId: l.aktionId, anzahl: l.anzahl, bis: l.bis)
            d.ausleihen.append(neu)
            d.gegenstandVon[neu.id] = d.lager[gi].id
            return leer(201)
        }
        if p.count == 3 && p[0] == "ausleihe" && p[2] == "zurueck" {
            d.ausleihen.removeAll { $0.id == p[1] }
            return leer()
        }
        return nil
    }

    // MARK: Benachrichtigungen

    private func nachrichten(_ p: [String], _ ich: Testkonto) -> Antwort? {
        if p.isEmpty { return ok(d.nachrichten.filter { !d.gelesen.contains("\(ich.id)/\($0.id)") }) }
        if p.count == 2 && p[1] == "gelesen" {
            d.gelesen.insert("\(ich.id)/\(p[0])")
            return leer()
        }
        return nil
    }

    private func reichweite() -> Antwort {
        let stunde = Zeit.stunde(.now)
        return ok(Reichweite(umkreis: 14, abteilung: 37, ruhezeit: stunde >= 21 || stunde < 8, umkreisAbends: 6, abteilungAbends: 22))
    }

    private func einstellung(_ a: Anfrage, _ ich: Testkonto) throws -> Antwort {
        if a.methode == "PUT" { d.einstellungen[ich.id] = try lesen(BenachrichtigungEinstellung.self, a) }
        return ok(d.einstellungen[ich.id] ?? BenachrichtigungEinstellung())
    }

    // MARK: Standorte

    private func orte(_ a: Anfrage, _ p: [String], _ ich: Testkonto) throws -> Antwort? {
        switch p.first {
        case "bewertungen":
            d.bewertungen.append((try lesen(Bewertung.self, a), .now))
            return leer(201)
        case "warnungen":
            guard leitung(ich, a.p("gliederung") ?? DemoIds.ov) else { return fehler(404, "keine") }
            let konflikte = d.bewertungen.filter { $0.0.gruende.contains(.KONFLIKTE) }
            let n = Dictionary(grouping: konflikte, by: { $0.0.name }).values.filter { $0.count >= 2 }.count
            if n == 0 { return fehler(404, "keine") }
            return ok(Warnung(orte: n, text: "An \(n) \(n == 1 ? "Ort wurden" : "Orten wurden") Teams mehrfach angefeindet. Details nur zusammengefasst."))
        case nil:
            let typ = OrtTyp(rawValue: a.p("typ") ?? "") ?? .INFOSTAND
            let zeit = a.p("zeit").flatMap(Tageszeit.init(rawValue:))
            let grenzen: [Tageszeit: ClosedRange<Int>] = [.VORMITTAG: 6...11, .NACHMITTAG: 12...16, .ABEND: 17...22]
            let passend = d.bewertungen.filter { b, am in b.typ == typ && (zeit == nil || grenzen[zeit!]!.contains(Zeit.stunde(am))) }
            let orte = Dictionary(grouping: passend, by: { $0.0.name }).map { name, liste -> GuterOrt in
                let b = liste.map(\.0)
                let n = Double(b.count)
                var zaehler: [Grund: Int] = [:]
                for g in b.flatMap(\.gruende) { zaehler[g, default: 0] += 1 }
                return GuterOrt(
                    name: name, lat: b.map(\.lat).reduce(0, +) / n, lon: b.map(\.lon).reduce(0, +) / n,
                    schnitt: Double(b.map(\.sterne).reduce(0, +)) / n, anzahl: b.count,
                    gruende: zaehler.sorted { $0.value == $1.value ? $0.key.rawValue < $1.key.rawValue : $0.value > $1.value }.map(\.key)
                )
            }
            return ok(orte.sorted { $0.schnitt > $1.schnitt })
        default:
            return nil
        }
    }

    private func einladung() -> Antwort {
        let token = String(UUID().uuidString.lowercased().replacingOccurrences(of: "-", with: "").prefix(16))
        return ok(Einladung(token: token, link: "http://localhost:8080/einladung/\(token)",
                            gueltigBis: .now.addingTimeInterval(7 * 86_400), antrag: "https://www.spd.de/"), 201)
    }

    private func meter(_ a: Ort, _ b: Ort) -> Double {
        let r = 6_371_000.0
        let rad = Double.pi / 180
        let dLat = (b.lat - a.lat) * rad
        let dLon = (b.lon - a.lon) * rad
        let h = sin(dLat / 2) * sin(dLat / 2) + cos(a.lat * rad) * cos(b.lat * rad) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(h.squareRoot(), (1 - h).squareRoot())
    }
}

/// Fängt Anfragen mit Demo-Token ab, alles andere geht ins Netz. Wie der OkHttp-Interceptor in OfflineDemo.kt.
struct DemoTransport: Transport {
    static let praefix = "demo:"

    let server: DemoServer
    let weiter: Transport
    /// ohne Konto gibt es kein Token, dann zählt, ob der Gast aus der Demo kommt
    let gast: @Sendable () -> Bool

    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let token = anfrage.value(forHTTPHeaderField: "Authorization")?.replacingOccurrences(of: "Bearer ", with: "")
        let konto = token.flatMap { $0.hasPrefix(Self.praefix) ? testkonto(String($0.dropFirst(Self.praefix.count))) : nil }
        guard konto != nil || (token == nil && gast()) else { return try await weiter.senden(anfrage) }
        let a = await server.bearbeiten(Anfrage(anfrage), konto)
        let url = anfrage.url ?? URL(string: "http://demo.invalid")!
        let h = HTTPURLResponse(url: url, statusCode: a.code, httpVersion: "HTTP/1.1", headerFields: ["Content-Type": a.typ])!
        return (a.daten, h)
    }
}
