import SwiftUI

struct LaufrouteAnsicht: View {
    let id: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var route: Route?
    @State private var fehler: String?

    var body: some View {
        Laden(wert: route, fehler: fehler, nochmal: { Task { await laden() } }) { r in
            let naechste = r.naechste
            List(r.tueren) { t in
                // Form und Farbe zusammen, damit der Stand auch ohne Farbsehen lesbar ist
                let ist = t.id == naechste?.id
                NavigationLink(value: Ziel.tuer(route: r.id, tuer: t.id)) {
                    HStack(spacing: 12) {
                        Image(systemName: t.besucht ? "checkmark.circle.fill" : ist ? "smallcircle.filled.circle" : "circle")
                            .foregroundStyle(t.besucht ? Color.green : ist ? Color.blue : Color.secondary)
                            .accessibilityLabel(t.besucht ? "besucht" : ist ? "als Nächstes" : "offen")
                        Text(t.adresse).fontWeight(ist ? .semibold : .regular)
                        Spacer()
                        Text(t.stand).font(.subheadline).foregroundStyle(.secondary)
                    }
                }
            }
            .safeAreaInset(edge: .bottom) {
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text("\(r.erledigt) von \(r.haushalte) Haushalten").font(.headline)
                        Spacer()
                        Marke(text: "live fürs Team", farbe: .green)
                    }
                    ProgressView(value: r.haushalte == 0 ? 0 : Double(r.erledigt) / Double(r.haushalte))
                        .tint(.green)
                    if let n = naechste {
                        HauptKnopf("Nächstes Haus: \(n.adresse)") { nav.zeige(.tuer(route: r.id, tuer: n.id)) }
                    } else {
                        HauptKnopf("Route fertig") { nav.zurueck() }
                    }
                }
                .padding(20)
                .background(.bar)
            }
        }
        .navigationTitle(route?.name ?? "")
        .navigationBarTitleDisplayMode(.inline)
        // nach jeder Tür kommt man hierher zurück, dann frisch holen
        .onAppear { Task { await laden() } }
    }

    private func laden() async {
        if route == nil { route = m.haustuer.ausSpeicher(id) }
        do {
            route = try await m.haustuer.route(id)
            fehler = nil
        } catch {
            if route == nil { fehler = fehlerText(error, "Route konnte nicht geladen werden.") }
        }
        // ohne Netz zeigt der Speicher den Stand nach den eigenen Besuchen
        if let lokal = m.haustuer.ausSpeicher(id) { route = lokal }
    }
}
