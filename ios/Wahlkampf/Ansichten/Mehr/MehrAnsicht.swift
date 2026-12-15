import SwiftUI

private let rollenKurz = [
    "KAMPAGNENLEITUNG": "Kampagnenleitung",
    "KOORDINATION": "Koordination",
    "MITGLIED": "Mitglied",
    "UNTERSTUETZER": "Unterstützer",
    "GEBIETSVERWALTUNG": "Gebiete",
    "KANDIDIERENDE": "Kandidierende",
]

struct MehrAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(\.openURL) private var oeffnen

    var body: some View {
        @Bindable var m = m
        let wartend = m.abgleich.ausstehend.count
        List {
            Section {
                NavigationLink(value: Ziel.gliederung) {
                    Zeile(titel: m.ich?.name ?? "…", untertitel: [m.rolle?.gliederung, m.rolle.map { rollenKurz[$0.rolle] ?? $0.rolle }, String(localized: "wechseln")].compactMap { $0 }.joined(separator: " · "), symbol: "person.crop.circle", farbe: .secondary)
                }
            }
            Section {
                NavigationLink(value: Ziel.benachrichtigungen) {
                    Zeile(titel: String(localized: "Benachrichtigungen"), untertitel: String(localized: "Spontanaktionen, Ruhezeit"), symbol: "bell", farbe: .secondary)
                }
                NavigationLink(value: Ziel.abgleich) {
                    Zeile(titel: String(localized: "Ohne Netz und Abgleich"), untertitel: wartend == 0 ? String(localized: "alles abgeglichen") : (wartend == 1 ? String(localized: "1 Eintrag wartet") : String(localized: "\(wartend) Einträge warten")), symbol: "wifi.slash", farbe: wartend > 0 ? .rot : .secondary)
                }
                NavigationLink(value: Ziel.material) {
                    Zeile(titel: String(localized: "Material"), untertitel: String(localized: "Plakate, Kontingente, Export"), symbol: "shippingbox", farbe: .secondary)
                }
                NavigationLink(value: Ziel.standorte) {
                    Zeile(titel: String(localized: "Standorte"), untertitel: String(localized: "bewerten und Vorschläge"), symbol: "star", farbe: .secondary)
                }
                NavigationLink(value: Ziel.konto) {
                    Zeile(titel: String(localized: "Konto und Daten"), untertitel: String(localized: "Export, Löschen"), symbol: "lock", farbe: .secondary)
                }
            }
            if m.ich?.hat("KANDIDIERENDE") == true {
                Section {
                    NavigationLink(value: Ziel.wahlkreis) {
                        Zeile(titel: String(localized: "Heute im Wahlkreis"), untertitel: String(localized: "wo du dazustoßen kannst"), symbol: "map", farbe: .secondary)
                    }
                }
            }
            Section {
                Picker(selection: $m.darstellung) {
                    ForEach(Darstellung.allCases, id: \.self) { Text(LocalizedStringKey($0.text)).tag($0) }
                } label: {
                    Label("Darstellung", systemImage: "circle.lefthalf.filled")
                }
                Button {
                    // die Sprache je App stellt iOS in den Einstellungen der App ein
                    if let u = URL(string: UIApplication.openSettingsURLString) { oeffnen(u) }
                } label: {
                    LabeledContent {
                        Text(Locale.current.localizedString(forLanguageCode: Locale.current.language.languageCode?.identifier ?? "de")?.capitalized ?? "")
                    } label: {
                        Label("Sprache", systemImage: "globe")
                    }
                }
                .tint(.primary)
            } footer: {
                Label("Sicherheitslücke melden · Quellcode · Datenschutz · Lizenzen", systemImage: "checkmark.shield")
                    .padding(.top, 8)
            }
        }
        .navigationTitle("Mehr")
    }
}
