import SwiftUI
import UserNotifications

/// auf etwa 500 m, genauer brauchen wir den Wohnort nicht
private func grob(_ x: Double) -> Double { (x * 200).rounded() / 200 }

struct BenachrichtigungenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(\.openURL) private var oeffnen
    @State private var e: BenachrichtigungEinstellung?
    @State private var fehler = false
    @State private var systemAus = false

    var body: some View {
        List {
            if systemAus {
                Hinweis(text: "Mitteilungen sind für die App ausgeschaltet.", art: .warnung, symbol: "bell.slash", knopf: "Einstellungen öffnen") {
                    if let u = URL(string: UIApplication.openNotificationSettingsURLString) { oeffnen(u) }
                }
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            }
            if fehler {
                Hinweis(text: "Einstellungen konnten nicht geladen oder gespeichert werden.", art: .warnung)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            Section {
                Toggle(isOn: binding(\.spontan)) {
                    VStack(alignment: .leading) {
                        Text("Spontanaktionen")
                        Text("in der Nähe deines Wohnorts").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                Toggle(isOn: binding(\.abends)) {
                    VStack(alignment: .leading) {
                        Text("Auch abends")
                        Text("sonst kommt alles nach der Ruhezeit").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
            }
            .disabled(e == nil)
            Section {
                LabeledContent {
                    Text("21:00 bis 8:00 Uhr")
                } label: {
                    Label("Ruhezeit", systemImage: "moon")
                }
                Button { wohnort() } label: {
                    Zeile(titel: String(localized: "Wohnort"), untertitel: e?.lat != nil ? String(localized: "gesetzt, auf ca. 500 m gerundet") : String(localized: "nicht gesetzt · antippen für aktuellen Standort"), symbol: "house", farbe: .secondary)
                }
                .tint(.primary)
                .disabled(e == nil)
            }
            Hinweis(text: "Nachrichten auf dem Sperrbildschirm enthalten keine Namen und keine Orte.", art: .ok)
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
        }
        .navigationTitle("Benachrichtigungen")
        .navigationBarTitleDisplayMode(.inline)
        .task {
            let s = await UNUserNotificationCenter.current().notificationSettings()
            systemAus = s.authorizationStatus == .denied
            do { e = try await m.nachrichten.einstellung() } catch { fehler = true }
        }
    }

    private func binding(_ k: WritableKeyPath<BenachrichtigungEinstellung, Bool>) -> Binding<Bool> {
        Binding(get: { e?[keyPath: k] ?? false }, set: { an in
            guard var neu = e else { return }
            neu[keyPath: k] = an
            speichern(neu)
        })
    }

    private func speichern(_ neu: BenachrichtigungEinstellung) {
        e = neu
        Task {
            do { try await m.nachrichten.speichern(neu) } catch { fehler = true }
        }
    }

    private func wohnort() {
        Task {
            guard let l = await m.standort.jetzt(), var neu = e else { return }
            neu.lat = grob(l.coordinate.latitude)
            neu.lon = grob(l.coordinate.longitude)
            speichern(neu)
        }
    }
}
