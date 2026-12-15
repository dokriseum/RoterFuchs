import SwiftUI

struct KontakteAnsicht: View {
    @Environment(AppModell.self) private var m
    @State private var suche = ""
    @State private var bearbeiten: Kontakt?

    var body: some View {
        let liste = m.kontakte.suchen(suche)
        List {
            if liste.isEmpty {
                if suche.trimmingCharacters(in: .whitespaces).isEmpty {
                    ContentUnavailableView {
                        Label("Noch keine Kontakte", systemImage: "person")
                    } description: {
                        Text("Wen du am Stand oder an der Tür kennenlernst, notierst du hier. Nur auf deinem Handy.")
                    } actions: {
                        Button("Kontakt anlegen") { bearbeiten = Kontakt(name: "") }.buttonStyle(.bordered)
                    }
                    .listRowBackground(Color.clear)
                } else {
                    ContentUnavailableView.search(text: suche).listRowBackground(Color.clear)
                }
            } else {
                Section {
                    ForEach(liste) { k in
                        Button { bearbeiten = k } label: {
                            Zeile(titel: k.name, untertitel: [k.ort, Zeit.datumKurz(k.kennengelernt), k.notiz?.nilWennLeer.map { "„\($0)“" }].compactMap { $0 }.joined(separator: " · "), symbol: "person", farbe: .secondary)
                        }
                        .tint(.primary)
                    }
                    .onDelete { i in for n in i { m.kontakte.loeschen(liste[n].id) } }
                }
            }
            Section {
                NavigationLink(value: Ziel.visitenkarte) {
                    Zeile(titel: "Meine Visitenkarte", untertitel: "teilen und Felder freigeben", symbol: "qrcode")
                }
                Button { bearbeiten = Kontakt(name: "") } label: {
                    Label("Kontakt von Hand anlegen", systemImage: "plus")
                }
            }
            // Gruppen mit Verweis auf Signal oder Matrix (NET-07) fehlen noch, wie unter Android
            Hinweis(text: "Dein Adressbuch bleibt auf dem Handy. Wir laden es nicht hoch.", art: .ok)
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
        }
        .navigationTitle("Kontakte")
        .searchable(text: $suche, prompt: "Name, Ort oder Notiz suchen")
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                NavigationLink(value: Ziel.einladen) { Label("Einladen", systemImage: "person.badge.plus") }
            }
        }
        .sheet(item: $bearbeiten) { k in
            NavigationStack { KontaktBearbeiten(kontakt: k) }
                .presentationDetents([.medium, .large])
        }
    }
}

private struct KontaktBearbeiten: View {
    let kontakt: Kontakt
    @Environment(AppModell.self) private var m
    @Environment(\.dismiss) private var schliessen
    @State private var name = ""
    @State private var ort = ""
    @State private var notiz = ""

    private var neu: Bool { !m.kontakte.alle.contains { $0.id == kontakt.id } }

    var body: some View {
        Form {
            TextField("Name", text: $name).textContentType(.name)
            TextField("Wo kennengelernt", text: $ort)
            TextField("Notiz", text: $notiz, axis: .vertical).lineLimit(2...6)
            if !neu {
                Button("Löschen", role: .destructive) {
                    m.kontakte.loeschen(kontakt.id)
                    schliessen()
                }
            }
        }
        .navigationTitle(neu ? "Neuer Kontakt" : kontakt.name)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) { Button("Abbrechen") { schliessen() } }
            ToolbarItem(placement: .confirmationAction) {
                Button("Speichern") {
                    var k = kontakt
                    k.name = name.trimmingCharacters(in: .whitespaces)
                    k.ort = ort.nilWennLeer
                    k.notiz = notiz.nilWennLeer
                    m.kontakte.speichern(k)
                    schliessen()
                }
                .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty)
            }
        }
        .onAppear {
            name = kontakt.name
            ort = kontakt.ort ?? ""
            notiz = kontakt.notiz ?? ""
        }
    }
}
