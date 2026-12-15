import SwiftUI

private enum MaterialFilter: CaseIterable {
    case alles, frei, beiMir

    var text: String {
        switch self {
        case .alles: "Alles"
        case .frei: "Verfügbar"
        case .beiMir: "Bei mir"
        }
    }
}

struct MaterialAusleihenAnsicht: View {
    let aktion: String?
    @Environment(AppModell.self) private var m
    @State private var liste: [Gegenstand]?
    @State private var fehler: String?
    @State private var filter = MaterialFilter.alles
    @State private var nachbestellt: Gegenstand?

    private var ich: String? { m.ich?.id }

    private var sichtbar: [Gegenstand] {
        let l = liste ?? []
        switch filter {
        case .alles: return l
        case .frei: return l.filter { $0.frei > 0 }
        case .beiMir: return l.filter { g in g.ausgeliehen.contains { $0.personId == ich } }
        }
    }

    var body: some View {
        List {
            Section {
                Kapseln(werte: MaterialFilter.allCases, text: \.text, gewaehlt: { $0 == filter }, waehlen: { filter = $0 })
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
            Section {
                ForEach(sichtbar) { g in zeile(g) }
                if liste == nil && fehler == nil { ProgressView().frame(maxWidth: .infinity) }
            } footer: {
                Text("Ausgeliehenes Material erscheint bei der Aktion unter „Wer bringt was?“.")
            }
        }
        .navigationTitle("Material in der Abteilung")
        .navigationBarTitleDisplayMode(.inline)
        .alert("Nachbestellen", isPresented: Binding(get: { nachbestellt != nil }, set: { if !$0 { nachbestellt = nil } })) {
            Button("OK") { nachbestellt = nil }
        } message: {
            Text("Nachbestellungen laufen über die Kreisgeschäftsstelle. Sag der Koordination Bescheid.")
        }
        .task { await laden() }
        .refreshable { await laden() }
    }

    private func zeile(_ g: Gegenstand) -> some View {
        let bei = g.ausgeliehen.first
        let unter: String
        if g.verbrauch {
            unter = "\(g.anzahl.formatted(.number.locale(Zeit.deutsch))) Stück"
        } else if let bei {
            unter = "\(g.ausgeliehen.count) bei \(vorname(bei.name))" + (bei.bis.map { " bis \(bisText($0))" } ?? "")
        } else {
            unter = g.lagerort ?? ""
        }
        let (marke, farbe): (String, Color) = {
            if g.verbrauch && g.knapp { return ("knapp", .orange) }
            if g.verbrauch { return ("genug", .secondary) }
            if g.frei == 0 && g.ausgeliehen.contains(where: { $0.personId == ich }) { return ("bei dir", .primary) }
            if g.frei == 0 { return ("bei \(vorname(g.ausgeliehen.first?.name ?? ""))", .secondary) }
            return ("\(g.frei) frei", .secondary)
        }()
        return HStack(alignment: .center) {
            Zeile(titel: !g.verbrauch && g.anzahl > 1 ? "\(g.name) (\(g.anzahl))" : g.name, untertitel: unter, symbol: "shippingbox")
            Spacer()
            VStack(alignment: .trailing, spacing: 8) {
                Marke(text: marke, farbe: farbe)
                if g.verbrauch && g.knapp {
                    Button("Nachbestellen") { nachbestellt = g }.buttonStyle(.bordered).controlSize(.small).tint(.primary)
                } else if !g.verbrauch && g.frei > 0 {
                    // in der Liste neutral, sonst stünde fünfmal Rot untereinander
                    Button("Ausleihen") { ausleihen(g) }.buttonStyle(.bordered).controlSize(.small).tint(.primary)
                }
            }
        }
    }

    private func vorname(_ n: String) -> String { String(n.split(separator: " ").first ?? "") }

    private func bisText(_ d: Date) -> String {
        Zeit.tagKurz(d).components(separatedBy: ",").first.map { "\($0) \(Zeit.uhrzeit(d)) Uhr" } ?? ""
    }

    private func laden() async {
        do {
            liste = try await m.material.liste(m.gliederung)
            fehler = nil
        } catch {
            fehler = fehlerText(error, "Material konnte nicht geladen werden.")
        }
    }

    private func ausleihen(_ g: Gegenstand) {
        Task {
            do {
                try await m.material.ausleihen(g.id, Ausleihen(aktionId: aktion))
            } catch {
                fehler = fehlerText(error, "Ausleihen ging nicht.")
            }
            await laden()
        }
    }
}
