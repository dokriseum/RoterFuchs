import Foundation
import Observation

// Dieselben Aufrufe wie die Repositories in android/core/data.
// Ohne Netz (URLError) wird gemerkt oder aus der Ablage gelesen.

@MainActor
final class AktionenRepository {
    private let api: Api
    private let ablage: Ablage
    private let abgleich: Abgleich

    init(api: Api, ablage: Ablage, abgleich: Abgleich) {
        self.api = api
        self.ablage = ablage
        self.abgleich = abgleich
        abgleich.sender["ANMELDEN"] = { [api] e in
            let teile = e.ziel.split(separator: "/").map(String.init)
            guard teile.count == 2 else { return }
            try await api.schicken("POST", "api/aktionen/\(teile[0])/schichten/\(teile[1])/teilnahme")
        }
        abgleich.sender["STRICH"] = { [api] e in
            let d = try Json.lesen(Strichliste.self, Data(e.daten.utf8))
            try await api.schicken("PATCH", "api/aktionen/\(e.ziel)/strichliste", body: d)
        }
    }

    func liste(_ gliederung: String, von: Date? = nil) async throws -> [Aktion] {
        do {
            let l: [Aktion] = try await api.get("api/aktionen", [("gliederung", gliederung), ("von", von.map(Json.text))])
            ablage.schreiben(l, "aktionen-\(gliederung)")
            return l
        } catch where error.offline {
            guard let alt = ablage.lesen([Aktion].self, "aktionen-\(gliederung)") else { throw error }
            return alt
        }
    }

    func eine(_ id: String) async throws -> Aktion {
        do {
            return try await api.get("api/aktionen/\(id)")
        } catch where error.offline {
            if let a = ausAblage(id) { return a }
            throw error
        }
    }

    private func ausAblage(_ id: String) -> Aktion? {
        let dateien = (try? FileManager.default.contentsOfDirectory(atPath: ablage.ordner.path)) ?? []
        for d in dateien where d.hasPrefix("aktionen-") {
            let name = String(d.dropLast(".json".count))
            if let a = ablage.lesen([Aktion].self, name)?.first(where: { $0.id == id }) { return a }
        }
        return nil
    }

    /// Ohne Netz wird die Anmeldung gemerkt und die Anzeige schon mal angepasst.
    func anmelden(_ aktion: String, _ schicht: String) async throws -> Aktion {
        do {
            return try await api.senden("POST", "api/aktionen/\(aktion)/schichten/\(schicht)/teilnahme")
        } catch where error.offline {
            abgleich.merken("ANMELDEN", "\(aktion)/\(schicht)")
            var alt = try await eine(aktion)
            alt.schichten = alt.schichten.map { s in
                guard s.id == schicht else { return s }
                var n = s
                n.meinStatus = "ANGEMELDET"
                n.angemeldet += 1
                return n
            }
            return alt
        }
    }

    func abmelden(_ aktion: String, _ schicht: String) async throws -> Aktion {
        try await api.senden("DELETE", "api/aktionen/\(aktion)/schichten/\(schicht)/teilnahme")
    }

    // offline geht das nicht, Bescheid geben muss sofort raus
    func spontan(_ s: Spontanaktion) async throws -> Aktion {
        try await api.senden("POST", "api/aktionen/spontan", body: s)
    }

    func genehmigung(_ id: String) async -> Genehmigung? {
        try? await api.get("api/aktionen/\(id)/genehmigung")
    }

    func strichliste(_ id: String) async throws -> Strichliste {
        try await api.get("api/aktionen/\(id)/strichliste")
    }

    /// Schickt nur die Differenz. Ohne Netz wird sie gemerkt und später nachgereicht.
    func zaehlen(_ id: String, _ d: Strichliste) async -> Strichliste? {
        do {
            return try await api.senden("PATCH", "api/aktionen/\(id)/strichliste", body: d)
        } catch where error.offline {
            abgleich.merken("STRICH", id, Json.textVon(d))
            return nil
        } catch {
            return nil
        }
    }

    // ohne Token, für Leute ohne Konto
    func oeffentliche(_ gliederung: String) async throws -> [Aktion] {
        try await api.get("api/oeffentlich/aktionen", [("gliederung", gliederung)], mitToken: false)
    }

    func alsGastAnmelden(_ a: GastAnmeldung) async throws {
        try await api.schicken("POST", "api/oeffentlich/anmeldung", body: a, mitToken: false)
    }

    /// nil, wenn man nicht kandidiert
    func wahlkreis() async throws -> Wahlkreis? {
        do {
            return try await api.get("api/aktionen/wahlkreis")
        } catch where error.verboten {
            return nil
        }
    }

    func nachbereitung(_ id: String) async throws -> Nachbereitung {
        try await api.get("api/aktionen/\(id)/nachbereitung")
    }

    func nachbereiten(_ id: String, _ n: Nachbereitung) async throws -> Nachbereitung {
        try await api.senden("PUT", "api/aktionen/\(id)/nachbereitung", body: n)
    }
}

@MainActor
final class MaterialRepository {
    private let api: Api

    init(api: Api) { self.api = api }

    func liste(_ gliederung: String) async throws -> [Gegenstand] {
        try await api.get("api/material", [("gliederung", gliederung)])
    }

    func zurAktion(_ aktion: String) async throws -> [Ausgeliehen] {
        try await api.get("api/aktionen/\(aktion)/material")
    }

    func ausleihen(_ id: String, _ a: Ausleihen) async throws {
        try await api.schicken("POST", "api/material/\(id)/ausleihen", body: a)
    }

    func zurueck(_ ausleihe: String) async throws {
        try await api.schicken("POST", "api/material/ausleihe/\(ausleihe)/zurueck")
    }
}

@MainActor
final class OrteRepository {
    private let api: Api

    init(api: Api) { self.api = api }

    func bewerten(_ b: Bewertung) async throws {
        try await api.schicken("POST", "api/orte/bewertungen", body: b)
    }

    func beste(_ gliederung: String, _ typ: OrtTyp, _ zeit: Tageszeit?) async throws -> [GuterOrt] {
        try await api.get("api/orte", [("gliederung", gliederung), ("typ", typ.rawValue), ("zeit", zeit?.rawValue)])
    }

    /// nil heißt keine Warnung oder keine Koordination, der Server schickt dann nichts
    func warnungen(_ gliederung: String) async -> Warnung? {
        try? await api.get("api/orte/warnungen", [("gliederung", gliederung)])
    }
}

@MainActor
final class AnliegenRepository {
    private let api: Api
    private let abgleich: Abgleich

    init(api: Api, abgleich: Abgleich) {
        self.api = api
        self.abgleich = abgleich
        abgleich.sender["ANLIEGEN"] = { [api] e in
            let a = try Json.lesen(NeuesAnliegen.self, Data(e.daten.utf8))
            try await api.schicken("POST", "api/anliegen", body: a)
        }
    }

    /// nil, wenn offline gemerkt
    func aufnehmen(_ a: NeuesAnliegen) async throws -> Anliegen? {
        do {
            return try await api.senden("POST", "api/anliegen", body: a)
        } catch where error.offline {
            abgleich.merken("ANLIEGEN", a.thema, Json.textVon(a))
            return nil
        }
    }

    func liste(_ gliederung: String) async throws -> [Anliegen] {
        try await api.get("api/anliegen", [("gliederung", gliederung)])
    }

    func eins(_ id: String) async throws -> Anliegen { try await api.get("api/anliegen/\(id)") }

    func stellen(_ id: String) async throws -> [Zustaendig] { try await api.get("api/anliegen/\(id)/stellen") }

    func weiterleiten(_ id: String, an: Zustaendig) async throws -> Anliegen {
        try await api.senden("POST", "api/anliegen/\(id)/weiterleiten", body: an)
    }

    func beantwortet(_ id: String, _ text: String?) async throws -> Anliegen {
        try await api.senden("PATCH", "api/anliegen/\(id)/status", body: NeuerStatus(status: "BEANTWORTET", text: text))
    }
}

@MainActor
final class HaustuerRepository {
    private let api: Api
    private let abgleich: Abgleich
    // die Route bleibt im Speicher, falls zwischendurch das Netz weg ist
    private var routen: [String: Route] = [:]
    private var kampagnen: [String: Kampagne] = [:]
    private let ablage: Ablage

    init(api: Api, ablage: Ablage, abgleich: Abgleich) {
        self.api = api
        self.ablage = ablage
        self.abgleich = abgleich
        abgleich.sender["BESUCH"] = { [api] e in
            let b = try Json.lesen(Besuch.self, Data(e.daten.utf8))
            try await api.schicken("POST", "api/haustuer/tueren/\(e.ziel)/besuch", body: b)
        }
    }

    func kampagnenLaden(_ gliederung: String) async throws -> [Kampagne] {
        let l: [Kampagne] = try await api.get("api/haustuer/kampagnen", [("gliederung", gliederung)])
        for k in l { kampagnen[k.id] = k }
        return l
    }

    func fragen(_ kampagne: String) -> [Frage] { kampagnen[kampagne]?.fragen ?? [] }

    func routenLaden(_ kampagne: String, _ gliederung: String) async throws -> [RouteKurz] {
        try await api.get("api/haustuer/kampagnen/\(kampagne)/routen", [("gliederung", gliederung)])
    }

    func route(_ id: String) async throws -> Route {
        do {
            let r: Route = try await api.get("api/haustuer/routen/\(id)")
            routen[id] = r
            return r
        } catch where error.offline {
            if let r = routen[id] { return r }
            throw error
        }
    }

    func besuchen(_ route: String, _ tuer: String, _ b: Besuch) async {
        do {
            try await api.schicken("POST", "api/haustuer/tueren/\(tuer)/besuch", body: b)
        } catch where error.offline {
            abgleich.merken("BESUCH", tuer, Json.textVon(b))
        } catch {
            // bleibt lokal sichtbar, der Server hat abgelehnt
        }
        if var r = routen[route] {
            r.tueren = r.tueren.map { $0.id == tuer ? $0.nach(b) : $0 }
            routen[route] = r
        }
    }

    func ausSpeicher(_ id: String) -> Route? { routen[id] }

    /// Leitfäden bleiben in der Ablage, dann gehen sie auch nach einem Neustart ohne Netz
    func leitfaden(_ kampagne: String) async throws -> Leitfaden {
        do {
            let l: Leitfaden = try await api.get("api/haustuer/kampagnen/\(kampagne)/leitfaden")
            ablage.schreiben(l, "leitfaden-\(kampagne)")
            return l
        } catch where error.offline {
            if let l = ablage.lesen(Leitfaden.self, "leitfaden-\(kampagne)") { return l }
            throw error
        }
    }

    func leitfadenOffline(_ kampagne: String) -> Bool {
        ablage.lesen(Leitfaden.self, "leitfaden-\(kampagne)") != nil
    }
}

@MainActor
final class PlakatRepository {
    private let api: Api
    private let abgleich: Abgleich
    private var motiveSpeicher: [Motiv]?

    init(api: Api, abgleich: Abgleich) {
        self.api = api
        self.abgleich = abgleich
        abgleich.sender["PLAKAT"] = { [api] e in
            let p = try Json.lesen(NeuesPlakat.self, Data(e.daten.utf8))
            try await api.schicken("POST", "api/plakate", body: p)
        }
        abgleich.sender["STATUS"] = { [api] e in
            let a = try Json.lesen(StatusAenderung.self, Data(e.daten.utf8))
            try await api.schicken("PUT", "api/plakate/\(e.ziel)/status", [("erzwingen", e.erzwingen ? "true" : nil)], body: a)
        }
    }

    func eins(_ id: String) async throws -> Plakat { try await api.get("api/plakate/\(id)") }

    func status(_ id: String, _ status: PlakatStatus, erzwingen: Bool = false) async throws -> StatusErgebnis {
        let a = StatusAenderung(status: status)
        do {
            let p: Plakat = try await api.senden("PUT", "api/plakate/\(id)/status", [("erzwingen", erzwingen ? "true" : nil)], body: a)
            return .gespeichert(p)
        } catch let f as HttpFehler where f.status == 409 {
            return .konflikt(aktuell: try Json.lesen(Plakat.self, f.daten))
        } catch where error.offline {
            abgleich.merken("STATUS", id, Json.textVon(a))
            return .gemerkt
        }
    }

    func motive() async throws -> [Motiv] {
        if let m = motiveSpeicher { return m }
        let m: [Motiv] = try await api.get("api/plakate/motive")
        motiveSpeicher = m
        return m
    }

    func liste(_ gliederung: String, motiv: String? = nil, aelterAls: Date? = nil) async throws -> [Plakat] {
        try await api.get("api/plakate", [("gliederung", gliederung), ("motiv", motiv), ("gesetztVor", aelterAls.map(Json.text))])
    }

    /// false, wenn offline gemerkt
    func setzen(_ p: NeuesPlakat) async throws -> Bool {
        do {
            try await api.schicken("POST", "api/plakate", body: p)
            return true
        } catch where error.offline {
            abgleich.merken("PLAKAT", p.id, Json.textVon(p))
            return false
        }
    }

    func abhaengen(_ gliederung: String, _ ort: Ort) async throws -> AbhaengRoute {
        try await api.get("api/plakate/abhaengen", [("gliederung", gliederung), ("lat", "\(ort.lat)"), ("lon", "\(ort.lon)")])
    }

    func uebersicht(_ gliederung: String) async throws -> Uebersicht {
        try await api.get("api/plakate/uebersicht", [("gliederung", gliederung)])
    }

    /// art ist „csv“ oder „geojson“
    func export(_ gliederung: String, _ art: String) async throws -> Data {
        try await api.roh("GET", "api/plakate/export.\(art)", [("gliederung", gliederung)])
    }
}

@MainActor
final class KontoRepository {
    private let api: Api
    private var zwischenspeicher: Ich?

    init(api: Api) { self.api = api }

    func ich(neuLaden: Bool = false) async throws -> Ich {
        if !neuLaden, let z = zwischenspeicher { return z }
        let i: Ich = try await api.get("api/me")
        zwischenspeicher = i
        return i
    }

    /// DS-05, als JSON so wie der Server es liefert
    func export() async throws -> Data { try await api.roh("GET", "api/me/export") }

    func loeschen() async throws {
        try await api.schicken("DELETE", "api/me")
        zwischenspeicher = nil
    }

    func vergessen() { zwischenspeicher = nil }
}

@MainActor
final class NachrichtenRepository {
    private let api: Api

    init(api: Api) { self.api = api }

    func neue() async throws -> [Nachricht] { try await api.get("api/nachrichten") }

    func gelesen(_ id: String) async throws {
        try await api.schicken("POST", "api/nachrichten/\(id)/gelesen")
    }

    func reichweite(_ gliederung: String, _ ort: Ort) async throws -> Reichweite {
        try await api.get("api/benachrichtigung/reichweite", [("gliederung", gliederung), ("lat", "\(ort.lat)"), ("lon", "\(ort.lon)")])
    }

    func einstellung() async throws -> BenachrichtigungEinstellung {
        try await api.get("api/einstellungen/benachrichtigung")
    }

    func speichern(_ e: BenachrichtigungEinstellung) async throws {
        try await api.schicken("PUT", "api/einstellungen/benachrichtigung", body: e)
    }
}

/// Kontakte bleiben auf dem Gerät. Einladungen kommen vom Server.
@MainActor
@Observable
final class KontakteRepository {
    @ObservationIgnored private let api: Api
    @ObservationIgnored private let ablage: Ablage
    private(set) var alle: [Kontakt]

    init(api: Api, ablage: Ablage) {
        self.api = api
        self.ablage = ablage
        alle = ablage.lesen([Kontakt].self, "kontakte") ?? []
    }

    func suchen(_ text: String) -> [Kontakt] {
        let t = text.trimmingCharacters(in: .whitespaces)
        let sortiert = alle.sorted { $0.kennengelernt > $1.kennengelernt }
        guard !t.isEmpty else { return sortiert }
        return sortiert.filter { k in
            [k.name, k.ort ?? "", k.notiz ?? ""].contains { $0.localizedCaseInsensitiveContains(t) }
        }
    }

    func speichern(_ k: Kontakt) {
        if let i = alle.firstIndex(where: { $0.id == k.id }) { alle[i] = k } else { alle.append(k) }
        ablage.schreiben(alle, "kontakte", schutz: .voll)
    }

    func loeschen(_ id: UUID) {
        alle.removeAll { $0.id == id }
        ablage.schreiben(alle, "kontakte", schutz: .voll)
    }

    /// nach dem Abmelden ist die Datei weg
    func neuLaden() {
        alle = ablage.lesen([Kontakt].self, "kontakte") ?? []
    }

    func einladen(_ gliederung: String) async throws -> Einladung {
        try await api.senden("POST", "api/einladungen", [("gliederung", gliederung)])
    }
}
