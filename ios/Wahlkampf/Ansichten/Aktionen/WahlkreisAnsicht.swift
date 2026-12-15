import MapKit
import SwiftUI

struct WahlkreisAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var w: Wahlkreis?
    @State private var fehler: String?

    var body: some View {
        Laden(wert: w, fehler: fehler, nochmal: { Task { await laden() } }) { w in
            let jetzt = Date.now
            List {
                Section {
                    Map {
                        ForEach(w.aktionen.filter { $0.ort != nil }) { a in
                            Annotation(a.titel, coordinate: a.ort!.koordinate) {
                                Button { nav.zeige(.aktion(a.id)) } label: {
                                    Image(systemName: a.typ.symbol)
                                        .font(.caption.weight(.semibold))
                                        .foregroundStyle(.white)
                                        .padding(7)
                                        .background(.rot, in: Circle())
                                }
                            }
                        }
                        UserAnnotation()
                    }
                    .mapControls { MapUserLocationButton() }
                    .aspectRatio(1.55, contentMode: .fit)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                }
                if w.aktionen.isEmpty {
                    Hinweis(text: "Heute ist hier nichts eingetragen.").listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                } else {
                    Section {
                        ForEach(w.aktionen) { a in
                            let vorbei = jetzt >= a.ende
                            let laeuft = !vorbei && jetzt >= a.beginn
                            HStack {
                                NavigationLink(value: Ziel.aktion(a.id)) {
                                    Zeile(titel: a.titel, untertitel: unter(a, laeuft: laeuft, vorbei: vorbei, jetzt: jetzt), symbol: a.typ.symbol)
                                }
                            }
                            .swipeActions { if !vorbei { Button("Dazustoßen") { nav.zeige(.aktion(a.id)) }.tint(.rot) } }
                        }
                    }
                }
                Hinweis(text: "Interne Treffpunkte sehen nur Mitglieder. Öffentlich erscheinen nur freigegebene Termine.", art: .ok)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .navigationTitle(w.map { "Heute im Wahlkreis \($0.name)" } ?? String(localized: "Heute im Wahlkreis"))
        .navigationBarTitleDisplayMode(.inline)
        .task { await laden() }
    }

    private func personen(_ n: Int) -> String { n == 1 ? "1 Person" : "\(n) Personen" }

    private func unter(_ a: Aktion, laeuft: Bool, vorbei: Bool, jetzt: Date) -> String {
        let alle = a.schichten.reduce(0) { $0 + $1.angemeldet }
        if laeuft {
            let vorOrt = a.schichten.filter { jetzt >= $0.beginn && jetzt < $0.ende }.reduce(0) { $0 + $1.angemeldet }
            return "jetzt · \(Zeit.zeitraum(a.beginn, a.ende)) · \(vorOrt) vor Ort"
        }
        if vorbei { return "\(Zeit.zeitraum(a.beginn, a.ende)) · \(personen(alle))" }
        return "ab \(Zeit.uhrzeit(a.beginn)) Uhr · \(personen(alle))"
    }

    private func laden() async {
        do {
            if let neu = try await m.aktionen.wahlkreis() { w = neu } else { fehler = String(localized: "Das sehen nur Kandidierende.") }
        } catch {
            fehler = String(localized: "Konnte nicht laden. Bist du online?")
        }
    }
}
