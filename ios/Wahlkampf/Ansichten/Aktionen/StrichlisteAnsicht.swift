import SwiftUI

struct StrichlisteAnsicht: View {
    let aktionId: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var aktion: Aktion?
    @State private var stand = Strichliste()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if let a = aktion {
                    let meine = a.schichten.first { $0.meinStatus == "ANGEMELDET" }
                    Text(a.titel + (meine.map { " · Schicht \(Zeit.zeitraum($0.beginn, $0.ende))" } ?? ""))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                // große Knöpfe, damit es mit einer Hand und Flyern in der anderen geht (BF-03)
                Zaehler(titel: "Gespräche", wert: stand.gespraeche) { zaehlen(Strichliste(gespraeche: $0)) }
                Zaehler(titel: "Flyer verteilt", wert: stand.flyer, schritt: 10) { zaehlen(Strichliste(flyer: $0)) }
                Zaehler(titel: "Neue Unterstützende", wert: stand.unterstuetzende) { zaehlen(Strichliste(unterstuetzende: $0)) }
                VStack(spacing: 0) {
                    Button { nav.zeige(.einladen) } label: {
                        zeile(Zeile(titel: "Interessierte Person einladen", untertitel: "Unterstützerkonto per QR oder Link", symbol: "person.badge.plus"))
                    }
                    Divider().padding(.leading, 60)
                    Button { nav.zeige(.anliegen(.INFOSTAND)) } label: {
                        zeile(Zeile(titel: "Anliegen aufnehmen", untertitel: "anonym, wird weitergeleitet", symbol: "bubble.left"))
                    }
                }
                .buttonStyle(.plain)
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 16)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle("Infostand läuft")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            // Nachbereitung geht erst nach dem Ende, über die Aktion
            Button { nav.zurueck() } label: { Text("Stand beenden").frame(maxWidth: .infinity) }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .tint(.primary)
        }
        .task {
            aktion = try? await m.aktionen.eine(aktionId)
            if let s = try? await m.aktionen.strichliste(aktionId) { stand = s }
        }
    }

    private func zeile(_ z: Zeile) -> some View {
        HStack {
            z
            Spacer()
            Image(systemName: "chevron.forward").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .contentShape(Rectangle())
    }

    /// sofort anzeigen, die Differenz geht zum Server oder in die Warteschlange
    private func zaehlen(_ d: Strichliste) {
        stand = stand + d
        Task { if let neu = await m.aktionen.zaehlen(aktionId, d) { stand = neu } }
    }
}
