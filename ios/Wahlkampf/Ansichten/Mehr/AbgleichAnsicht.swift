import SwiftUI

struct AbgleichAnsicht: View {
    @Environment(AppModell.self) private var m
    @State private var laeuft = false

    var body: some View {
        let wartend = m.abgleich.wartend
        let konflikte = m.abgleich.konflikte
        List {
            if let seit = wartend.map(\.erstellt).min() {
                Hinweis(text: "Offline seit \(Zeit.uhrzeitGenau(seit)) Uhr. Alles wird auf dem Gerät gesichert.", art: .warnung, symbol: "wifi.slash")
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                Section("Wartet auf Netz") {
                    ForEach(wartend) { e in
                        Zeile(titel: titel(e), untertitel: e.fehler.map { "Fehler: \($0) · \(e.versuche) Versuche" } ?? "seit \(Zeit.uhrzeitGenau(e.erstellt)) Uhr", symbol: symbol(e.art), farbe: .secondary)
                    }
                }
            } else if konflikte.isEmpty {
                Hinweis(text: "Alles abgeglichen.", art: .ok)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            ForEach(konflikte) { e in
                KonfliktKarte(e: e)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .navigationTitle("Ohne Netz und Abgleich")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            if !wartend.isEmpty {
                HauptKnopf("Jetzt abgleichen", laedt: laeuft) {
                    laeuft = true
                    Task {
                        _ = await m.abgleich.anstossen().value
                        laeuft = false
                    }
                }
            }
        }
    }

    private func symbol(_ art: String) -> String {
        switch art {
        case "PLAKAT", "STATUS": "doc.richtext"
        case "BESUCH": "door.left.hand.closed"
        case "ANLIEGEN": "bubble.left"
        case "ANMELDEN": "person.badge.plus"
        case "STRICH": "number"
        default: "icloud.and.arrow.up"
        }
    }

    private func titel(_ e: Ausstehend) -> String {
        switch e.art {
        case "PLAKAT": String(localized: "Plakat gesetzt")
        case "STATUS": String(localized: "Plakat-Status")
        case "BESUCH": String(localized: "Haustür-Besuch")
        case "ANLIEGEN": String(localized: "Anliegen · \(e.ziel)")
        case "ANMELDEN": String(localized: "Anmeldung zur Aktion")
        case "STRICH": String(localized: "Strichliste")
        default: e.art
        }
    }
}

private struct KonfliktKarte: View {
    let e: Ausstehend
    @Environment(AppModell.self) private var m

    var body: some View {
        // bisher kommen Konflikte nur vom Plakat-Status
        let server = e.konflikt.flatMap { try? Json.lesen(Plakat.self, Data($0.utf8)) }
        let ich = try? Json.lesen(StatusAenderung.self, Data(e.daten.utf8))
        VStack(alignment: .leading, spacing: 10) {
            Label("Konflikt bei Plakat" + (server.map { " #\($0.nummer)" } ?? ""), systemImage: "exclamationmark.triangle")
                .font(.headline)
                .labelStyle(WarnStil())
            if let server, let ich {
                Text("Du: „\(ich.status.text)“ um \(Zeit.uhrzeitGenau(ich.am)). Zuletzt gemeldet: „\(server.status.text)“ um \(Zeit.uhrzeitGenau(server.statusAm)). Der neuere Stand gilt.")
            } else {
                Text("Der Server hat einen anderen Stand.")
            }
            // klein und in der Karte, der rote Hauptknopf unten bleibt „Jetzt abgleichen“
            HStack(spacing: 8) {
                Button("Meiner gilt") { m.abgleich.meinerGilt(e.nr) }.buttonStyle(.bordered).tint(.primary)
                Button("So lassen") { m.abgleich.soLassen(e.nr) }.buttonStyle(.borderedProminent)
            }
            .controlSize(.small)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(.orange.opacity(0.7), lineWidth: 1))
    }
}

private struct WarnStil: LabelStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 8) {
            configuration.icon.foregroundStyle(.orange)
            configuration.title
        }
    }
}
