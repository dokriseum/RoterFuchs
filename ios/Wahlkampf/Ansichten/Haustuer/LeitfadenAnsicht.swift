import SwiftUI

struct LeitfadenAnsicht: View {
    let kampagne: String
    @Environment(AppModell.self) private var m
    @State private var l: Leitfaden?
    @State private var fehler: String?
    @State private var offen: Set<Int> = []

    var body: some View {
        Laden(wert: l, fehler: fehler) { l in
            List {
                Section {
                    HStack {
                        if m.haustuer.leitfadenOffline(kampagne) { Marke(text: "ohne Netz verfügbar", farbe: .green) }
                        if let s = l.stand { Text("Stand \(Zeit.tagPunkt(s))").font(.caption).foregroundStyle(.secondary) }
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 0, trailing: 16))
                }
                Section("Einstieg") { Text(l.einstieg) }
                Section("Kernbotschaft") { Text(l.kernbotschaft) }
                if !l.einwaende.isEmpty {
                    Section("Wenn jemand sagt …") {
                        ForEach(Array(l.einwaende.enumerated()), id: \.offset) { i, e in
                            DisclosureGroup(isExpanded: Binding(
                                get: { offen.contains(i) },
                                set: { if $0 { offen.insert(i) } else { offen.remove(i) } }
                            )) {
                                Text(e.antwort).padding(.vertical, 4)
                            } label: {
                                Text(e.satz).fontWeight(.semibold)
                            }
                        }
                    }
                }
                if let u = l.unangenehm {
                    Hinweis(text: u, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
            }
        }
        .navigationTitle("Leitfaden")
        .navigationBarTitleDisplayMode(.inline)
        .task {
            do {
                l = try await m.haustuer.leitfaden(kampagne)
            } catch {
                fehler = String(localized: "Kein Netz und noch nicht gespeichert. Einmal mit Netz öffnen, dann geht es auch offline.")
            }
        }
    }
}
