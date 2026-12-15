import Foundation

// Gleiche Namen und Felder wie in android/core/data, damit beide Apps
// dasselbe JSON vom Backend lesen.

// MARK: - Aktionen

enum AktionsTyp: String, Codable, CaseIterable, Hashable, Sendable {
    case INFOSTAND, HAUSTUER, PLAKATE, VERTEILEN, VERANSTALTUNG

    var text: String {
        switch self {
        case .INFOSTAND: "Infostand"
        case .HAUSTUER: "Haustür"
        case .PLAKATE: "Plakate"
        case .VERTEILEN: "Verteilen"
        case .VERANSTALTUNG: "Veranstaltung"
        }
    }
}

enum Sichtbarkeit: String, Codable, CaseIterable, Hashable, Sendable {
    case GLIEDERUNG, PARTEIWEIT, OEFFENTLICH

    var text: String {
        switch self {
        case .GLIEDERUNG: "Abteilung"
        case .PARTEIWEIT: "parteiweit"
        case .OEFFENTLICH: "öffentlich"
        }
    }
}

enum NurAbteilung: Vorgabe { static var wert: Sichtbarkeit { .GLIEDERUNG } }

struct Ort: Codable, Hashable, Sendable {
    var lat: Double
    var lon: Double
}

struct Schicht: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var beginn: Date
    var ende: Date
    var plaetze: Int
    @Standard<Null> var angemeldet: Int = 0
    @Standard<Null> var warteliste: Int = 0
    var meinStatus: String?

    var frei: Int { max(plaetze - angemeldet, 0) }
}

struct Aktion: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var gliederungId: String
    var typ: AktionsTyp
    var titel: String
    var ortText: String?
    var ort: Ort?
    var beginn: Date
    var ende: Date
    var treffpunkt: String?
    var personenBenoetigt: Int?
    var material: String?
    @Standard<NurAbteilung> var sichtbarkeit: Sichtbarkeit = .GLIEDERUNG
    @Standard<Falsch> var spontan: Bool = false
    @Standard<Leer<Schicht>> var schichten: [Schicht] = []
    var serieId: String?

    var frei: Int { schichten.reduce(0) { $0 + $1.frei } }
    var binDabei: Bool { schichten.contains { $0.meinStatus != nil } }
}

struct Genehmigung: Codable, Hashable, Sendable {
    var behoerde: String
    var aktenzeichen: String?
    var status: String
    var bis: String?
}

struct Strichliste: Codable, Hashable, Sendable {
    @Standard<Null> var gespraeche: Int = 0
    @Standard<Null> var flyer: Int = 0
    @Standard<Null> var unterstuetzende: Int = 0

    static func + (a: Strichliste, b: Strichliste) -> Strichliste {
        Strichliste(gespraeche: a.gespraeche + b.gespraeche, flyer: a.flyer + b.flyer, unterstuetzende: a.unterstuetzende + b.unterstuetzende)
    }
}

struct GastAnmeldung: Codable, Hashable, Sendable {
    var schichtId: String
    var vorname: String
    var kontakt: String
    var einverstanden: Bool
}

struct Spontanaktion: Codable, Hashable, Sendable {
    var gliederungId: String
    var typ: AktionsTyp
    var ort: Ort
    var ortText: String?
    var inEinerStunde = false
    var umkreis = true
    var ganzeAbteilung = false
}

struct Nachbereitung: Codable, Hashable, Sendable {
    @Standard<Null> var teilnehmende: Int = 0
    @Standard<Null> var flyer: Int = 0
    @Standard<Null> var plakate: Int = 0
    @Standard<Null> var gespraeche: Int = 0
    var freitext: String?
    @Standard<Null> var fotos: Int = 0
    var am: Date?
}

struct Wahlkreis: Codable, Hashable, Sendable {
    var gliederungId: String
    var name: String
    var aktionen: [Aktion]
}

// MARK: - Konto

struct RollenZuordnung: Codable, Hashable, Sendable {
    var gliederungId: String
    var gliederung: String
    var typ: String
    var rolle: String
}

struct Ich: Codable, Hashable, Sendable {
    var id: String
    var name: String?
    @Standard<Leer<RollenZuordnung>> var rollen: [RollenZuordnung] = []

    func hat(_ r: String...) -> Bool { rollen.contains { r.contains($0.rolle) } }
}

func rolleText(_ rolle: String) -> String {
    switch rolle {
    case "MITGLIED": "Mitglied"
    case "KOORDINATION": "Koordination"
    case "KAMPAGNENLEITUNG": "Kampagnenleitung"
    case "UNTERSTUETZER": "Unterstützer"
    case "GEBIETSVERWALTUNG": "Gebietsverwaltung"
    case "ADMINISTRATION": "Administration"
    case "KANDIDIERENDE": "Kandidierende"
    default: rolle.lowercased()
    }
}

// MARK: - Material

struct Ausgeliehen: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var personId: String
    var name: String
    var aktionId: String?
    @Standard<Eins> var anzahl: Int = 1
    var bis: Date?
}

struct Gegenstand: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var name: String
    var art: String
    var anzahl: Int
    var frei: Int
    @Standard<Falsch> var knapp: Bool = false
    var lagerort: String?
    @Standard<Leer<Ausgeliehen>> var ausgeliehen: [Ausgeliehen] = []

    var verbrauch: Bool { art == "VERBRAUCH" }
}

struct Ausleihen: Codable, Hashable, Sendable {
    var aktionId: String?
    var anzahl = 1
    var bis: Date?
}

// MARK: - Standorte

enum OrtTyp: String, Codable, CaseIterable, Hashable, Sendable {
    case INFOSTAND, VERTEILEN, PLAKAT

    var text: String {
        switch self {
        case .INFOSTAND: "Infostand"
        case .VERTEILEN: "Verteilen"
        case .PLAKAT: "Plakat"
        }
    }
}

enum Grund: String, Codable, CaseIterable, Hashable, Sendable {
    case LAUFKUNDSCHAFT, WETTERSCHUTZ, STROM, KONFLIKTE, GENEHMIGUNG_SCHWIERIG

    var text: String {
        switch self {
        case .LAUFKUNDSCHAFT: "Laufkundschaft"
        case .WETTERSCHUTZ: "Wetterschutz"
        case .STROM: "Strom"
        case .KONFLIKTE: "Konflikte"
        case .GENEHMIGUNG_SCHWIERIG: "Genehmigung schwierig"
        }
    }
}

enum Tageszeit: String, Codable, CaseIterable, Hashable, Sendable {
    case VORMITTAG, NACHMITTAG, ABEND

    var text: String {
        switch self {
        case .VORMITTAG: "Vormittag"
        case .NACHMITTAG: "Nachmittag"
        case .ABEND: "Abend"
        }
    }
}

struct Warnung: Codable, Hashable, Sendable {
    var orte: Int
    var text: String
}

struct Bewertung: Codable, Hashable, Sendable {
    var gliederungId: String
    var name: String
    var lat: Double
    var lon: Double
    var typ: OrtTyp
    var sterne: Int
    @Standard<LeereMenge<Grund>> var gruende: Set<Grund> = []
}

struct GuterOrt: Codable, Hashable, Sendable {
    var name: String
    var lat: Double
    var lon: Double
    var schnitt: Double
    var anzahl: Int
    @Standard<Leer<Grund>> var gruende: [Grund] = []
}

// MARK: - Anliegen

enum Quelle: String, Codable, CaseIterable, Hashable, Sendable {
    case HAUSTUER, INFOSTAND, VERANSTALTUNG

    var text: String {
        switch self {
        case .HAUSTUER: "Haustür"
        case .INFOSTAND: "Infostand"
        case .VERANSTALTUNG: "Veranstaltung"
        }
    }
}

struct AnliegenKontakt: Codable, Hashable, Sendable {
    var vorname: String
    var kontakt: String
    var weg = "EMAIL"
    var sprache = "de"
    var einwilligungText: String?
}

struct NeuesAnliegen: Codable, Hashable, Sendable {
    var gliederungId: String
    var quelle: String
    var thema: String
    var text: String
    var lat: Double?
    var lon: Double?
    var kontakt: AnliegenKontakt?
}

struct Schritt: Codable, Hashable, Sendable {
    var status: String
    var text: String?
    var am: Date
}

enum Stelle: String, Codable, CaseIterable, Hashable, Sendable {
    case ABTEILUNG, KANDIDIERENDE, FRAKTION, FACHREFERAT
}

struct Anliegen: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var nummer: Int
    var quelle: String
    var thema: String
    var text: String
    var stimmbezirk: String?
    var status: String
    var zustaendig: String?
    var stelle: Stelle?
    var frist: String?
    @Standard<Falsch> var antwortGewuenscht: Bool = false
    var erstellt: Date
    @Standard<Leer<Schritt>> var verlauf: [Schritt] = []
}

struct Zustaendig: Codable, Hashable, Sendable {
    var stelle: Stelle
    var name: String
    var beschreibung: String
}

struct NeuerStatus: Codable, Hashable, Sendable {
    var status: String
    var text: String?
}

let themen = ["Wohnen", "Bus und Bahn", "Kita und Schule", "Sicherheit", "Sauberkeit", "Anderes"]

// MARK: - Haustür

struct Frage: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var text: String
    var antworten: [String]
    @Standard<Falsch> var vonAbteilung: Bool = false
}

struct Kampagne: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var titel: String
    var beschreibung: String?
    var bis: String?
    var fragen: [Frage]
}

struct RouteKurz: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var name: String
    var haushalte: Int
    var erledigt: Int
    var team: [String]
}

/// was an einer geöffneten Tür passiert ist
enum Ergebnis: String, Codable, CaseIterable, Hashable, Sendable {
    case GESPRAECH, MATERIAL, KEIN_INTERESSE

    var text: String {
        switch self {
        case .GESPRAECH: "Gespräch"
        case .MATERIAL: "Material abgegeben"
        case .KEIN_INTERESSE: "Kein Interesse"
        }
    }
}

/// Eine Hausnummer mit ihren Haushalten. Heißt wie in der Android-App und der Tabelle noch Tuer.
struct Tuer: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var strasse: String
    var hausnr: String
    var klingeln: Int
    var lat: Double
    var lon: Double
    var reihenfolge: Int
    /// nil heißt: noch nicht besucht
    var geoeffnet: Int?
    @Standard<Null> var gespraeche: Int = 0
    @Standard<Null> var material: Int = 0
    @Standard<Null> var keinInteresse: Int = 0
    var am: Date?

    var adresse: String { "\(strasse) \(hausnr)" }
    var besucht: Bool { geoeffnet != nil }

    /// kurz für die Liste, z. B. „2 von 6 offen · 1 Gespräch“
    var stand: String {
        guard let offen = geoeffnet else { return "\(klingeln) Haushalte" }
        if offen == 0 { return "niemand da" }
        let rede = gespraeche > 0 ? " · \(gespraeche) Gespräch" + (gespraeche > 1 ? "e" : "") : ""
        return "\(offen) von \(klingeln) offen" + rede
    }

    /// so sieht das Haus nach dem Besuch aus, auch ohne Antwort vom Server
    func nach(_ b: Besuch, am jetzt: Date = .now) -> Tuer {
        var t = self
        t.klingeln = b.klingeln
        t.geoeffnet = b.geoeffnet
        t.gespraeche = b.tueren.filter { $0.ergebnis == .GESPRAECH }.count
        t.material = b.tueren.filter { $0.ergebnis == .MATERIAL }.count
        t.keinInteresse = b.tueren.filter { $0.ergebnis == .KEIN_INTERESSE }.count
        t.am = jetzt
        return t
    }
}

struct Route: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var name: String
    var kampagneId: String
    var tueren: [Tuer]

    var haushalte: Int { tueren.reduce(0) { $0 + $1.klingeln } }
    var erledigt: Int { tueren.filter(\.besucht).reduce(0) { $0 + $1.klingeln } }
    var naechste: Tuer? { tueren.first { !$0.besucht } }
}

struct Einwand: Codable, Hashable, Sendable {
    var satz: String
    var antwort: String
}

struct Leitfaden: Codable, Hashable, Sendable {
    var einstieg: String
    var kernbotschaft: String
    @Standard<Leer<Einwand>> var einwaende: [Einwand] = []
    var unangenehm: String?
    var stand: String?
}

struct AnDerTuer: Codable, Hashable, Sendable {
    var ergebnis: Ergebnis
    @Standard<LeereZuordnung> var antworten: [String: String] = [:]
}

/// Besuch an einem Haus. `klingeln` sind die Haushalte laut Klingelschild,
/// `tueren` hat je geöffnete Tür einen Eintrag, also genau `geoeffnet` Stück.
struct Besuch: Codable, Hashable, Sendable {
    var klingeln: Int
    var geoeffnet: Int
    @Standard<Leer<AnDerTuer>> var tueren: [AnDerTuer] = []
}

// MARK: - Plakate

enum Format: String, Codable, CaseIterable, Hashable, Sendable {
    case A1, A0, DREIECKSTAENDER, GROSSFLAECHE

    var text: String {
        switch self {
        case .A1: "A1"
        case .A0: "A0"
        case .DREIECKSTAENDER: "Dreieckständer"
        case .GROSSFLAECHE: "Großfläche"
        }
    }
}

enum Traeger: String, Codable, CaseIterable, Hashable, Sendable {
    case LATERNE, BAUM, ZAUN, SONSTIGES

    var text: String {
        switch self {
        case .LATERNE: "Laterne"
        case .BAUM: "Baum"
        case .ZAUN: "Zaun"
        case .SONSTIGES: "Sonstiges"
        }
    }
}

enum PlakatStatus: String, Codable, CaseIterable, Hashable, Sendable {
    case HAENGT, BESCHAEDIGT, ENTWENDET, ABGEHAENGT

    var text: String {
        switch self {
        case .HAENGT: "hängt"
        case .BESCHAEDIGT: "beschädigt"
        case .ENTWENDET: "entwendet"
        case .ABGEHAENGT: "abgehängt"
        }
    }
}

enum Haengt: Vorgabe { static var wert: PlakatStatus { .HAENGT } }

struct Motiv: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var name: String
    var beschreibung: String?
    var ersetztDurch: String?
}

struct Plakat: Codable, Hashable, Sendable, Identifiable {
    var id: String
    @Standard<Null> var nummer: Int = 0
    var gliederungId: String
    var motivId: String?
    var format: Format
    var traeger: Traeger
    var lat: Double
    var lon: Double
    @Standard<Haengt> var status: PlakatStatus = .HAENGT
    var gesetztAm: Date
    var statusAm: Date
    var gesetztVonName: String?
}

struct AbhaengRoute: Codable, Hashable, Sendable {
    var wahltag: String
    var frist: String
    var gesamt: Int
    var abgehaengt: Int
    var route: [Plakat]
    var laengeMeter: Int
    var ersterAbstandMeter: Int?
}

struct Kontingent: Codable, Hashable, Sendable {
    var gliederung: String
    var art: String
    var genutzt: Int
    var genehmigt: Int
}

struct Motivtausch: Codable, Hashable, Sendable {
    var alt: String
    var neu: String
    var ab: String
    var betroffen: Int
}

struct Uebersicht: Codable, Hashable, Sendable {
    var bestellt: Int
    var haengen: Int
    var uebrig: Int
    @Standard<Leer<Kontingent>> var kontingente: [Kontingent] = []
    @Standard<Leer<Motivtausch>> var motivtausch: [Motivtausch] = []
}

struct StatusAenderung: Codable, Hashable, Sendable {
    var status: PlakatStatus
    var am: Date = .now
}

struct NeuesPlakat: Codable, Hashable, Sendable {
    var id = UUID().uuidString.lowercased()
    var gliederungId: String
    var motivId: String?
    var format: Format
    var traeger: Traeger
    var lat: Double
    var lon: Double
    var gesetztAm: Date = .now
}

enum StatusErgebnis: Sendable {
    case gespeichert(Plakat)
    case konflikt(aktuell: Plakat)
    case gemerkt
}

// MARK: - Nachrichten und Kontakte

struct Nachricht: Codable, Hashable, Sendable, Identifiable {
    var id: String
    var titel: String
    var text: String
    var aktionId: String?
    var erstellt: Date
}

struct Reichweite: Codable, Hashable, Sendable {
    var umkreis: Int
    var abteilung: Int
    var ruhezeit: Bool
    var umkreisAbends: Int
    var abteilungAbends: Int
}

struct BenachrichtigungEinstellung: Codable, Hashable, Sendable {
    @Standard<Falsch> var spontan: Bool = false
    @Standard<Falsch> var abends: Bool = false
    var lat: Double?
    var lon: Double?
}

struct Einladung: Codable, Hashable, Sendable {
    var token: String
    var link: String
    var gueltigBis: Date
    var antrag: String
}

/// Kontakte liegen nur auf dem Gerät, wie in der Android-App
struct Kontakt: Codable, Hashable, Sendable, Identifiable {
    var id = UUID()
    var name: String
    var ort: String?
    var notiz: String?
    var kennengelernt: Date = .now
}
