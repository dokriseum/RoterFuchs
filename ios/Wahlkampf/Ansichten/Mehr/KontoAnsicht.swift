import SwiftUI

struct KontoAnsicht: View {
    @Environment(AppModell.self) private var m
    @State private var fehler: String?
    @State private var fragen = false
    @State private var datei: URL?
    @State private var abmeldenFragen = false

    var body: some View {
        List {
            Section("Was wir über dich speichern") {
                ForEach([
                    ("Teilnahmen an Aktionen", "bis du dich abmeldest"),
                    ("Standortverlauf", "nie"),
                    ("Haustür-Ergebnisse", "nur zusammengefasst, ohne dich"),
                    ("Kontakte aus der App", "nur auf dem Handy"),
                ], id: \.0) { was, wie in
                    LabeledContent {
                        Text(LocalizedStringKey(wie)).fontWeight(.semibold).foregroundStyle(.primary).multilineTextAlignment(.trailing)
                    } label: {
                        Text(LocalizedStringKey(was)).foregroundStyle(.secondary)
                    }
                }
            }
            Section {
                Button { exportieren() } label: {
                    Zeile(titel: String(localized: "Meine Daten exportieren"), untertitel: String(localized: "als JSON-Datei"), symbol: "square.and.arrow.down", farbe: .secondary)
                }
                Button {
                    if m.abgleich.ausstehend.isEmpty { m.sitzung.abmelden() } else { abmeldenFragen = true }
                } label: {
                    Zeile(titel: String(localized: "Abmelden"), symbol: "rectangle.portrait.and.arrow.right", farbe: .secondary)
                }
            }
            .tint(.primary)
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
            Section {
                Button("Konto löschen", role: .destructive) { fragen = true }
                    .frame(maxWidth: .infinity)
            } footer: {
                Text("Mitgliedsdaten bleiben im Mitgliedernetz. Gelöscht werden deine Teilnahmen und Einstellungen in dieser App.")
            }
        }
        .navigationTitle("Konto und Daten")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $datei) { TeilenBlatt(datei: $0).presentationDetents([.medium, .large]) }
        .alert("Konto wirklich löschen?", isPresented: $fragen) {
            Button("Löschen", role: .destructive) { loeschen() }
            Button("Abbrechen", role: .cancel) {}
        } message: {
            Text("Das lässt sich nicht rückgängig machen. Vorher exportieren?")
        }
        .alert("Noch nicht abgeglichen", isPresented: $abmeldenFragen) {
            Button("Trotzdem abmelden", role: .destructive) { m.sitzung.abmelden() }
            Button("Abbrechen", role: .cancel) {}
        } message: {
            Text("\(m.abgleich.ausstehend.count) Einträge sind noch nicht beim Server. Beim Abmelden gehen sie verloren.")
        }
    }

    private func exportieren() {
        fehler = nil
        Task {
            do {
                datei = try exportDatei(try await m.konto.export(), "meine-daten-\(Zeit.tagText(.now)).json")
            } catch {
                fehler = fehlerText(error, "Export hat nicht geklappt.")
            }
        }
    }

    private func loeschen() {
        Task {
            do {
                try await m.konto.loeschen()
                m.sitzung.abmelden()
            } catch {
                fehler = fehlerText(error, "Löschen hat nicht geklappt.")
            }
        }
    }
}
