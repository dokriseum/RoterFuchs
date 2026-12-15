import SwiftUI

private let sprachen = [("de", "Deutsch"), ("tr", "Türkçe"), ("ar", "العربية"), ("ru", "Русский"), ("uk", "Українська")]

// Arabisch, Russisch und Ukrainisch fehlen noch, wie in der Android-App
private let einwilligungText = [
    "de": "Damit wir Ihnen antworten können, speichern wir Ihren Vornamen und einen Kontaktweg. Nur für dieses Anliegen. Nach der Antwort löschen wir die Angaben.",
    "tr": "Size cevap verebilmemiz için adınızı ve bir iletişim bilginizi kaydediyoruz. Sadece bu konu için. Cevaptan sonra bilgileri siliyoruz.",
]

struct AnliegenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var quelle: Quelle
    @State private var thema = themen[0]
    @State private var text = ""
    @State private var antwort = false
    @State private var einwilligung: AnliegenKontakt?
    @State private var zeigeEinwilligung = false
    @State private var fehler: String?
    @State private var speichert = false

    init(quelle: Quelle) {
        _quelle = State(initialValue: quelle)
    }

    var body: some View {
        Form {
            Section("Wo?") {
                Picker("Wo?", selection: $quelle) {
                    ForEach(Quelle.allCases, id: \.self) { Text($0.text).tag($0) }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
            }
            Section("Thema") {
                // im Entwurf ein Dropdown mit Unterthemen, reicht erstmal so
                Picker("Thema", selection: $thema) {
                    ForEach(themen, id: \.self) { Text($0).tag($0) }
                }
            }
            Section("Was ist das Anliegen?") {
                TextField("Kurz in eigenen Worten", text: $text, axis: .vertical).lineLimit(4...10)
            }
            Hinweis(text: "Ort: nur der Stimmbezirk. Keine Adresse, kein Name, keine Parteipräferenz.", art: .ok, symbol: "mappin")
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            Section {
                Toggle(isOn: Binding(get: { antwort }, set: { an in
                    if an && einwilligung == nil { zeigeEinwilligung = true } else { antwort = an }
                })) {
                    VStack(alignment: .leading) {
                        Text("Person will über den Stand informiert werden")
                        Text("Kontakt nur mit Einwilligung").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                if let e = einwilligung, antwort {
                    Label("\(e.vorname) · \(e.kontakt)", systemImage: "checkmark.seal").foregroundStyle(.secondary)
                }
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
        }
        .navigationTitle("Anliegen aufnehmen")
        .navigationBarTitleDisplayMode(.inline)
        .scrollDismissesKeyboard(.interactively)
        .untenKnopf {
            HauptKnopf("Speichern und weiterleiten", aktiv: !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, laedt: speichert) { speichern() }
        }
        .sheet(isPresented: $zeigeEinwilligung) {
            NavigationStack {
                EinwilligungAnsicht { k in
                    einwilligung = k
                    antwort = true
                    zeigeEinwilligung = false
                }
            }
        }
    }

    private func speichern() {
        speichert = true
        fehler = nil
        Task {
            defer { speichert = false }
            let ort = await m.standort.jetzt()?.ort
            let n = NeuesAnliegen(gliederungId: m.gliederung, quelle: quelle.rawValue, thema: thema, text: text.trimmingCharacters(in: .whitespacesAndNewlines), lat: ort?.lat, lon: ort?.lon, kontakt: antwort ? einwilligung : nil)
            do {
                // offline gemerkt: dann eben später weiterleiten
                if let a = try await m.anliegen.aufnehmen(n) { nav.ersetzen(.weiterleiten(a.id)) } else { nav.zurueck() }
            } catch {
                fehler = fehlerText(error, "Speichern hat nicht geklappt.")
            }
        }
    }
}

private struct EinwilligungAnsicht: View {
    let fertig: (AnliegenKontakt) -> Void
    @Environment(\.dismiss) private var schliessen
    @State private var sprache = "de"
    @State private var vorname = ""
    @State private var kontakt = ""
    @State private var ok = false
    private let jetzt = Date.now

    private var textJetzt: String { einwilligungText[sprache] ?? einwilligungText["de"]! }

    var body: some View {
        Form {
            Section {
                Picker("Sprache", selection: $sprache) {
                    ForEach(sprachen, id: \.0) { Text($0.1).tag($0.0) }
                }
                Text(textJetzt)
                    .font(.body)
                    .environment(\.layoutDirection, sprache == "ar" ? .rightToLeft : .leftToRight)
            }
            Section {
                TextField("Vorname", text: $vorname).textContentType(.givenName)
                TextField("Telefon oder E-Mail", text: $kontakt)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
            Section {
                Toggle("Ich bin einverstanden.", isOn: $ok).fontWeight(.semibold)
            } footer: {
                Label("Wird mit Text und Uhrzeit gespeichert: \(Zeit.uhrzeitGenau(jetzt)) Uhr", systemImage: "clock")
            }
        }
        .navigationTitle("Einwilligung")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) { Button("Abbrechen") { schliessen() } }
        }
        .untenKnopf {
            HauptKnopf("Bestätigt, zurück zum Anliegen", aktiv: ok && !vorname.trimmingCharacters(in: .whitespaces).isEmpty && !kontakt.trimmingCharacters(in: .whitespaces).isEmpty) {
                let k = kontakt.trimmingCharacters(in: .whitespaces)
                fertig(AnliegenKontakt(vorname: vorname.trimmingCharacters(in: .whitespaces), kontakt: k, weg: k.contains("@") ? "EMAIL" : "SMS", sprache: sprache, einwilligungText: textJetzt))
            }
        }
    }
}
