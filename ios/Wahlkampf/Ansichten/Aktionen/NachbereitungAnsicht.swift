import SwiftUI

struct NachbereitungAnsicht: View {
    let id: String
    let titel: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var n: Nachbereitung?
    @State private var fehler: String?
    @State private var speichert = false

    var body: some View {
        Laden(wert: n, fehler: n == nil ? fehler : nil, nochmal: { Task { await laden() } }) { wert in
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(titel).font(.subheadline).foregroundStyle(.secondary)
                    if wert.am == nil {
                        Hinweis(text: "Vorschlag aus Anmeldungen und Strichliste. Bitte prüfen.")
                    }
                    Zaehler(titel: "Wie viele waren da?", wert: wert.teilnehmende) { n?.teilnehmende = max(wert.teilnehmende + $0, 0) }
                    Zaehler(titel: "Flyer verteilt", wert: wert.flyer, schritt: 10) { n?.flyer = max(wert.flyer + $0, 0) }
                    Zaehler(titel: "Plakate aufgehängt", wert: wert.plakate) { n?.plakate = max(wert.plakate + $0, 0) }
                    Zaehler(titel: "Gespräche", wert: wert.gespraeche) { n?.gespraeche = max(wert.gespraeche + $0, 0) }
                    Text("Was war los?").font(.headline).padding(.top, 8)
                    TextField("Wetter, Stimmung, was nächstes Mal anders laufen soll", text: Binding(
                        get: { n?.freitext ?? "" },
                        set: { n?.freitext = $0 }
                    ), axis: .vertical)
                    .lineLimit(4...10)
                    .padding(12)
                    .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 10))
                    if let fehler { Hinweis(text: fehler, art: .warnung) }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 16)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(Color(.systemGroupedBackground))
        }
        .navigationTitle("Nachbereitung")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Speichern", aktiv: n != nil, laedt: speichert) { speichern() }
        }
        .task { await laden() }
    }

    private func laden() async {
        do {
            n = try await m.aktionen.nachbereitung(id)
            fehler = nil
        } catch {
            fehler = fehlerText(error, "Laden ging nicht.")
        }
    }

    private func speichern() {
        guard let wert = n else { return }
        speichert = true
        Task {
            defer { speichert = false }
            do {
                _ = try await m.aktionen.nachbereiten(id, wert)
                nav.zurueck()
            } catch {
                fehler = fehlerText(error, "Speichern ging nicht. Ist die Aktion schon vorbei?")
            }
        }
    }
}
