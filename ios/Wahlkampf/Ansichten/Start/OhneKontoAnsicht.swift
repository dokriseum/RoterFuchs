import SwiftUI

// ohne Konto wissen wir die Abteilung nicht. Für die Demo fest, später kommt sie aus dem Link (QR am Stand)
private let demoAbteilung = "00000000-0000-0000-0000-000000001111"

struct OhneKontoAnsicht: View {
    let zurueck: () -> Void
    @Environment(AppModell.self) private var m
    @State private var liste: [Aktion]?
    @State private var gewaehlt: Aktion?
    @State private var leicht = false
    @State private var vorname = ""
    @State private var kontakt = ""
    @State private var einverstanden = false
    @State private var gesendet: Bool?
    @State private var sendet = false

    var body: some View {
        Form {
            Section {
                Toggle("Leichte Sprache", isOn: $leicht)
            }
            if let a = gewaehlt {
                Section {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(a.titel).font(.headline)
                        Text("\(Zeit.tagKurz(a.beginn)), \(Zeit.zeitraum(a.beginn, a.ende))" + (a.ortText.map { " · \($0)" } ?? ""))
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                if gesendet == true {
                    Section {
                        Hinweis(
                            text: leicht
                                ? "Danke! Wir haben dir eine Nachricht geschickt. Tippe dort auf den Link. Dann bist du dabei."
                                : "Fast geschafft. Bitte bestätige über den Link in der Nachricht, die wir dir geschickt haben.",
                            art: .ok
                        )
                    }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                } else {
                    Section {
                        TextField("Vorname", text: $vorname)
                            .textContentType(.givenName)
                        TextField("E-Mail oder Telefon", text: $kontakt)
                            .textContentType(.emailAddress)
                            .keyboardType(.emailAddress)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                    } footer: {
                        Text(leicht
                            ? "Wir schicken dir einen Link. Tippe darauf. Dann bist du angemeldet. Nach 30 Tagen löschen wir deinen Namen wieder."
                            : "Wir schicken dir einen Link. Erst wenn du darauf tippst, bist du angemeldet. 30 Tage nach der Aktion löschen wir deine Angaben automatisch.")
                    }
                    Section {
                        Toggle(isOn: $einverstanden) {
                            Text(leicht
                                ? "Die Ansprechperson darf mich wegen dieser Aktion anrufen oder anschreiben."
                                : "Ich bin einverstanden, dass die Ansprechperson mich für diese Aktion kontaktiert.")
                        }
                    }
                    if gesendet == false {
                        Hinweis(text: "Das hat nicht geklappt. Hast du Internet?", art: .warnung)
                            .listRowInsets(EdgeInsets())
                            .listRowBackground(Color.clear)
                    }
                }
            } else {
                Section {
                    if let liste {
                        ForEach(liste) { a in
                            Button { gewaehlt = a } label: {
                                Zeile(titel: a.titel, untertitel: "\(Zeit.tagKurz(a.beginn)), \(Zeit.zeitraum(a.beginn, a.ende))")
                            }
                            .tint(.primary)
                        }
                        if liste.isEmpty { Text("Gerade nichts geplant").foregroundStyle(.secondary) }
                    } else {
                        ProgressView()
                    }
                } header: {
                    Text(leicht ? "Wo willst du helfen? Tippe auf eine Aktion." : "Öffentliche Aktionen in den nächsten 30 Tagen")
                        .textCase(nil)
                }
            }
        }
        .navigationTitle("Mitmachen ohne Konto")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden()
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button {
                    if gewaehlt != nil { gewaehlt = nil; gesendet = nil } else { zurueck() }
                } label: {
                    Label("Zurück", systemImage: "chevron.backward")
                }
            }
        }
        .untenKnopf(zeigen: gewaehlt != nil && gesendet != true) {
            HauptKnopf("Anmelden", aktiv: einverstanden && !vorname.trimmingCharacters(in: .whitespaces).isEmpty && kontakt.count >= 5, laedt: sendet) {
                anmelden()
            }
        }
        .task {
            liste = (try? await m.aktionen.oeffentliche(demoAbteilung)) ?? []
        }
    }

    private func anmelden() {
        guard let a = gewaehlt, let s = a.schichten.first(where: { $0.frei > 0 }) ?? a.schichten.first else { return }
        sendet = true
        Task {
            defer { sendet = false }
            do {
                try await m.aktionen.alsGastAnmelden(GastAnmeldung(schichtId: s.id, vorname: vorname, kontakt: kontakt, einverstanden: true))
                gesendet = true
            } catch {
                gesendet = false
            }
        }
    }
}
