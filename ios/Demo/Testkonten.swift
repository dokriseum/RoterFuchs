import Foundation

/// Gliederungen wie in backend/src/main/resources/db/demo, damit beide Demos zusammenpassen
struct DemoGliederung: Sendable {
    let id: String
    let name: String
    let typ: String
    let oben: String?
}

enum DemoIds {
    static let bund = "00000000-0000-0000-0000-000000000001"
    static let lv = "00000000-0000-0000-0000-000000000011"
    static let kv = "00000000-0000-0000-0000-000000000111"
    static let ov = "00000000-0000-0000-0000-000000001111"
    static let karlshorst = "00000000-0000-0000-0000-000000001112"

    static let helga = "2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01"
    static let mehmet = "7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02"
    static let tom = "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05"
    static let lea = "9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04"
}

let demoGliederungen = [
    DemoGliederung(id: DemoIds.bund, name: "Bundesebene", typ: "BUND", oben: nil),
    DemoGliederung(id: DemoIds.lv, name: "LV Berlin", typ: "LV", oben: DemoIds.bund),
    DemoGliederung(id: DemoIds.kv, name: "Kreis Lichtenberg", typ: "KV", oben: DemoIds.lv),
    DemoGliederung(id: DemoIds.ov, name: "Abt. Friedrichsfelde/Rummelsburg", typ: "OV", oben: DemoIds.kv),
    DemoGliederung(id: DemoIds.karlshorst, name: "Abt. Karlshorst", typ: "OV", oben: DemoIds.kv),
]

func demoGliederung(_ id: String) -> DemoGliederung? { demoGliederungen.first { $0.id == id } }

/// die Gliederung und alles darunter
func unterbau(_ id: String) -> Set<String> {
    var ergebnis: Set<String> = [id]
    var neu: Set<String> = [id]
    while !neu.isEmpty {
        neu = Set(demoGliederungen.filter { $0.oben.map(neu.contains) ?? false }.map(\.id)).subtracting(ergebnis)
        ergebnis.formUnion(neu)
    }
    return ergebnis
}

struct Testkonto: Sendable, Identifiable {
    let kennung: String
    let id: String
    let name: String
    /// Gliederung und Rolle, die erste ist die Startgliederung
    let rollen: [(gliederung: String, rolle: String)]
    let text: String

    /// Rollen gelten auch für alles darunter
    func hatIn(_ gliederung: String, _ r: String...) -> Bool {
        rollen.contains { r.contains($0.rolle) && unterbau($0.gliederung).contains(gliederung) }
    }
}

/// Für jede Rolle ein Konto. Gäste haben keins, die gehen über „Ohne Konto mitmachen“.
let testkonten = [
    Testkonto(kennung: "tom", id: DemoIds.tom, name: "Tom Becker",
              rollen: [(DemoIds.ov, "UNTERSTUETZER")], text: "Unterstützer ohne Parteibuch"),
    Testkonto(kennung: "mehmet", id: DemoIds.mehmet, name: "Mehmet Yılmaz",
              rollen: [(DemoIds.ov, "MITGLIED")], text: "Mitglied in Friedrichsfelde/Rummelsburg"),
    Testkonto(kennung: "helga", id: DemoIds.helga, name: "Helga Meier",
              rollen: [(DemoIds.ov, "MITGLIED"), (DemoIds.kv, "KOORDINATION"), (DemoIds.lv, "MITGLIED")],
              text: "Koordination im Kreis Lichtenberg"),
    Testkonto(kennung: "jana", id: "4f9a8b21-3c6d-4e70-b1a2-6e5f4d3c2b03", name: "Jana Krüger",
              rollen: [(DemoIds.lv, "KAMPAGNENLEITUNG")], text: "Kampagnenleitung Landesverband"),
    Testkonto(kennung: "lea", id: DemoIds.lea, name: "Lea Schulz",
              rollen: [(DemoIds.karlshorst, "MITGLIED"), (DemoIds.kv, "KANDIDIERENDE")],
              text: "Kandidiert im Wahlkreis Lichtenberg"),
    Testkonto(kennung: "sven", id: "5d4c3b2a-1f0e-4d9c-8b7a-6e5d4c3b2a06", name: "Sven Wolff",
              rollen: [(DemoIds.kv, "GEBIETSVERWALTUNG")], text: "Gebietsverwaltung im Kreis, darf im Backend Stimmbezirke einspielen"),
    Testkonto(kennung: "kai", id: "8a7b6c5d-4e3f-4a2b-9c1d-0e9f8a7b6c07", name: "Kai Lorenz",
              rollen: [(DemoIds.bund, "ADMINISTRATION")], text: "Administration, darf im Backend Stimmbezirke einspielen"),
]

func testkonto(_ kennung: String) -> Testkonto? { testkonten.first { $0.kennung == kennung } }
