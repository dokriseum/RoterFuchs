import SwiftUI

struct RouteWaehlenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var laedt = true
    @State private var kampagne: Kampagne?
    @State private var routen: [RouteKurz] = []
    @State private var gewaehlt: String?
    @State private var fehler: String?

    var body: some View {
        List {
            if laedt { ProgressView().frame(maxWidth: .infinity).listRowBackground(Color.clear) }
            if let fehler {
                Hinweis(text: fehler, art: .warnung, knopf: "Nochmal versuchen") { Task { await laden() } }
                    .listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
            if !laedt && fehler == nil && kampagne == nil {
                ContentUnavailableView("Gerade läuft keine Haustür-Kampagne.", systemImage: "door.left.hand.closed")
                    .listRowBackground(Color.clear)
            }
            if let k = kampagne {
                Section {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Marke(text: "Kampagne Landesverband", farbe: .blue)
                            if let bis = k.bis { Text("bis \(Zeit.tagPunkt(bis))").font(.caption).foregroundStyle(.secondary) }
                        }
                        Text(k.titel).font(.title3.bold())
                        if let b = k.beschreibung { Text(b).font(.subheadline).foregroundStyle(.secondary) }
                    }
                    .padding(.vertical, 4)
                }
                Section("Deine Laufroute") {
                    ForEach(routen) { r in
                        Button { gewaehlt = r.id } label: {
                            HStack {
                                Zeile(titel: r.name, untertitel: "\(r.haushalte) Haushalte · " + (r.team.isEmpty ? "noch frei" : "Team " + r.team.map { String($0.split(separator: " ").first ?? "") }.joined(separator: " und ")), symbol: "point.topleft.down.to.point.bottomright.curvepath")
                                Spacer()
                                Image(systemName: r.id == gewaehlt ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(r.id == gewaehlt ? Color.green : Color(.tertiaryLabel))
                                    .font(.title3)
                            }
                        }
                        .tint(.primary)
                        .accessibilityAddTraits(r.id == gewaehlt ? .isSelected : [])
                    }
                }
                Section {
                    NavigationLink(value: Ziel.leitfaden(k.id)) { Label("Leitfaden lesen", systemImage: "text.book.closed") }
                }
            }
        }
        .navigationTitle("Haustür")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Route starten", aktiv: gewaehlt != nil) { gewaehlt.map { nav.zeige(.laufroute($0)) } }
        }
        .task { await laden() }
    }

    private func laden() async {
        laedt = true
        fehler = nil
        defer { laedt = false }
        do {
            // bisher gibt es je Gliederung nur eine laufende Kampagne
            let k = try await m.haustuer.kampagnenLaden(m.gliederung).first
            kampagne = k
            if let k { routen = try await m.haustuer.routenLaden(k.id, m.gliederung) } else { routen = [] }
            if gewaehlt == nil { gewaehlt = routen.first { $0.erledigt < $0.haushalte }?.id }
        } catch {
            fehler = fehlerText(error, "Kampagne konnte nicht geladen werden.")
        }
    }
}
