import BackgroundTasks
import SwiftUI

@main
struct WahlkampfApp: App {
    @State private var modell = AppModell(demo: Umgebung.demo)
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        let m = modell
        WindowGroup {
            Wurzel()
                .environment(modell)
                .preferredColorScheme(modell.schema)
                .tint(.rot)
        }
        .onChange(of: phase) { _, neu in
            switch neu {
            case .active: modell.abgleich.anstossen()
            case .background: if modell.sitzung.angemeldet { Hintergrund.planen() }
            default: break
            }
        }
        .backgroundTask(.appRefresh(Hintergrund.aufgabe)) {
            await Hintergrund.lauf(m)
        }
    }
}

/// Anmeldung, Gliederung wählen oder die Reiter
struct Wurzel: View {
    @Environment(AppModell.self) private var m
    @State private var ohneKonto = false

    var body: some View {
        Group {
            if !m.sitzung.angemeldet {
                NavigationStack {
                    if ohneKonto {
                        OhneKontoAnsicht(zurueck: { ohneKonto = false })
                    } else {
                        AnmeldungAnsicht(ohneKonto: { ohneKonto = true })
                    }
                }
            } else if m.sitzung.gliederungId == nil {
                NavigationStack {
                    GliederungAnsicht(weiter: { m.sitzung.gliederungId = $0 })
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) {
                                Button("Abmelden") { m.sitzung.abmelden() }
                            }
                        }
                }
            } else {
                Hauptansicht()
                    .task(id: m.sitzung.gliederungId) { await m.ichLaden() }
                    .task { await Hintergrund.erlaubnisFragen() }
            }
        }
        .onChange(of: m.sitzung.angemeldet) { _, an in if !an { ohneKonto = false } }
    }
}
