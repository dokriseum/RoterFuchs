import SwiftUI

/// Wo bist du aktiv? Nach der Anmeldung und unter Mehr zum Wechseln.
struct GliederungAnsicht: View {
    let weiter: (String) -> Void
    @Environment(AppModell.self) private var m
    @State private var rollen: [RollenZuordnung]?
    @State private var fehler: String?
    @State private var auswahl: String?

    var body: some View {
        List {
            Section {
                Text("Deine Rollen kommen aus dem Mitgliedernetz. Du kannst später jederzeit wechseln.")
                    .foregroundStyle(.secondary)
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung, knopf: "Nochmal versuchen") { Task { await laden() } }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            } else if let rollen {
                Section {
                    ForEach(gruppiert(rollen), id: \.id) { g in
                        Button { auswahl = g.id } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(g.name)
                                    Text(g.rollen).font(.subheadline).foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: g.id == auswahl ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(g.id == auswahl ? Color.green : Color(.tertiaryLabel))
                                    .font(.title3)
                            }
                        }
                        .tint(.primary)
                        .accessibilityAddTraits(g.id == auswahl ? .isSelected : [])
                    }
                }
                if rollen.contains(where: { ["KOORDINATION", "KAMPAGNENLEITUNG"].contains($0.rolle) }) {
                    Hinweis(text: "Für die Rolle Koordination fragen wir zusätzlich einen zweiten Faktor ab.")
                        .listRowInsets(EdgeInsets())
                        .listRowBackground(Color.clear)
                }
                Hinweis(text: "Gebiet, Karten und Leitfäden werden für die Arbeit ohne Netz auf dem Gerät gespeichert, geschützt durch die Gerätesperre.", art: .ok, symbol: "wifi.slash")
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            } else {
                ProgressView().frame(maxWidth: .infinity)
            }
        }
        .navigationTitle("Wo bist du aktiv?")
        .untenKnopf {
            HauptKnopf("Weiter", aktiv: auswahl != nil) { auswahl.map(weiter) }
        }
        .task { await laden() }
    }

    private func laden() async {
        fehler = nil
        do {
            let i = try await m.konto.ich(neuLaden: true)
            m.ich = i
            rollen = i.rollen
            if auswahl == nil { auswahl = m.sitzung.gliederungId ?? i.rollen.first?.gliederungId }
        } catch {
            fehler = fehlerText(error, "Konnte deine Rollen nicht laden.")
        }
    }

    private struct Gruppe { let id: String; let name: String; let rollen: String }

    // eine Gliederung kann mehrfach vorkommen (Mitglied + Koordination)
    private func gruppiert(_ r: [RollenZuordnung]) -> [Gruppe] {
        var reihenfolge: [String] = []
        var je: [String: [RollenZuordnung]] = [:]
        for z in r {
            if je[z.gliederungId] == nil { reihenfolge.append(z.gliederungId) }
            je[z.gliederungId, default: []].append(z)
        }
        return reihenfolge.map { id in
            let l = je[id]!
            return Gruppe(id: id, name: l[0].gliederung, rollen: l.map { rolleText($0.rolle) }.joined(separator: " · "))
        }
    }
}

/// aus Mehr heraus: wählen und zurück zu Heute
struct GliederungWechselnAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav

    var body: some View {
        GliederungAnsicht { id in
            m.sitzung.gliederungId = id
            nav.pfade = [:]
            nav.reiter = .heute
        }
    }
}
