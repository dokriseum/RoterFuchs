import SwiftUI

/// Ziel „Wahlkampf Demo“: Offline-Demo mit Testkonten, siehe OfflineDemo
enum Umgebung {
    @MainActor
    static func demo(_ sitzung: Sitzung) -> Demo? { OfflineDemo(sitzung: sitzung) }
}

/// Die Anmeldung legt ein Token „demo:<kennung>“ an, das nie abläuft. Alles mit diesem
/// Token beantwortet der DemoServer im Speicher. Ein Server oder Keycloak wird nicht gebraucht.
@MainActor
final class OfflineDemo: Demo {
    private let sitzung: Sitzung
    private let server = DemoServer()

    init(sitzung: Sitzung) {
        self.sitzung = sitzung
        // für die UI-Tests: jedes Mal frisch an der Anmeldung starten
        if ProcessInfo.processInfo.arguments.contains("-demoNeu") {
            sitzung.abmelden()
            Ablage.standard.alles()
        }
    }

    // ohne Konto gibt es kein Token, dann merken wir uns, dass der Gast aus der Demo kommt
    nonisolated static var gast: Bool {
        get { UserDefaults.standard.bool(forKey: "demoGast") }
        set { UserDefaults.standard.set(newValue, forKey: "demoGast") }
    }

    func transport(_ netz: Transport) -> Transport {
        DemoTransport(server: server, weiter: netz, gast: { OfflineDemo.gast })
    }

    func anmelden(_ k: Testkonto) {
        OfflineDemo.gast = false
        sitzung.gliederungId = k.rollen.first?.gliederung
        sitzung.speichern(Tokens(access: DemoTransport.praefix + k.kennung, refresh: nil, ablauf: .distantFuture))
    }

    func anmeldebereich(ohneKonto: @escaping () -> Void) -> AnyView {
        AnyView(Anmeldebereich(demo: self, ohneKonto: ohneKonto))
    }
}

private struct Anmeldebereich: View {
    let demo: OfflineDemo
    let ohneKonto: () -> Void
    @State private var offen = false

    var body: some View {
        Button { offen = true } label: {
            Label("Offline-Demo ohne Server", systemImage: "wifi.slash").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .controlSize(.large)
        .tint(.primary)
        .onAppear { OfflineDemo.gast = false }
        .sheet(isPresented: $offen) {
            NavigationStack {
                List {
                    Section {
                        ForEach(testkonten) { k in
                            Button {
                                offen = false
                                demo.anmelden(k)
                            } label: {
                                Zeile(titel: k.name, untertitel: k.text, symbol: "person", farbe: .secondary)
                            }
                            .tint(.primary)
                            .accessibilityIdentifier("demo-\(k.kennung)")
                        }
                    }
                    Section {
                        Button {
                            offen = false
                            OfflineDemo.gast = true
                            ohneKonto()
                        } label: {
                            Zeile(titel: "Gast", untertitel: "Ohne Konto, sieht nur öffentliche Aktionen", symbol: "person.fill.questionmark", farbe: .secondary)
                        }
                        .tint(.primary)
                        .accessibilityIdentifier("demo-gast")
                    }
                }
                .navigationTitle("Als wer anmelden?")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("Abbrechen") { offen = false } }
                }
            }
        }
    }
}
