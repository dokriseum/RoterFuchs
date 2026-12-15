import SwiftUI

struct AktionenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var alle: [Aktion]?
    @State private var fehler: String?
    @State private var filter: AktionsTyp?

    private var sichtbar: [Aktion] { (alle ?? []).filter { filter == nil || $0.typ == filter } }

    /// nach Tag in Berlin
    private var nachTag: [(Date, [Aktion])] {
        var reihenfolge: [Date] = []
        var je: [Date: [Aktion]] = [:]
        for a in sichtbar {
            let t = Zeit.kalender.startOfDay(for: a.beginn)
            if je[t] == nil { reihenfolge.append(t) }
            je[t, default: []].append(a)
        }
        return reihenfolge.map { ($0, je[$0]!) }
    }

    var body: some View {
        List {
            Section {
                Kapseln(werte: [nil] + AktionsTyp.allCases.map(Optional.some), text: { $0?.text ?? "Alle" }, gewaehlt: { $0 == filter }, waehlen: { filter = $0 })
                    .listRowInsets(EdgeInsets(top: 0, leading: 0, bottom: 0, trailing: 0))
                    .listRowBackground(Color.clear)
            }
            if let fehler, alle == nil {
                Hinweis(text: fehler, art: .warnung, knopf: "Nochmal versuchen") { Task { await laden() } }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            } else if alle == nil {
                ProgressView().frame(maxWidth: .infinity).listRowBackground(Color.clear)
            } else if sichtbar.isEmpty {
                ContentUnavailableView(
                    filter == nil ? "Noch keine Aktionen geplant" : "Keine Aktion dieser Art",
                    systemImage: "calendar",
                    description: Text("Sobald deine Abteilung etwas plant, steht es hier.")
                )
                .listRowBackground(Color.clear)
            }
            ForEach(nachTag, id: \.0) { tag, liste in
                Section(Zeit.tagLang(tag)) {
                    ForEach(liste) { a in
                        NavigationLink(value: Ziel.aktion(a.id)) { AktionZeile(aktion: a) }
                    }
                }
            }
        }
        .navigationTitle("Aktionen")
        .task(id: m.gliederung) { await laden() }
        .refreshable { await laden() }
    }

    private func laden() async {
        do {
            alle = try await m.aktionen.liste(m.gliederung)
            fehler = nil
        } catch {
            fehler = fehlerText(error, "Aktionen konnten nicht geladen werden. Prüf dein Netz und lade neu.")
        }
    }
}
