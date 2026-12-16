import SwiftUI

struct EinladenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var einladung: Einladung?
    @State private var fehler: String?
    @State private var name = ""
    @State private var notiz = ""

    var body: some View {
        Form {
            Section {
                Text("Die Person scannt den Code und legt ein Unterstützerkonto an. Mitglied werden kann sie später über einen Link.")
                    .foregroundStyle(.secondary)
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                HStack {
                    Spacer()
                    if let e = einladung {
                        QRBild(text: e.link)
                            .frame(width: 200, height: 200)
                            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(.separator), lineWidth: 1))
                    } else if fehler == nil {
                        ProgressView().frame(height: 200)
                    }
                    Spacer()
                }
                .listRowBackground(Color.clear)
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
            if let e = einladung {
                Section {
                    ShareLink(item: "Komm zu uns in die Abteilung: \(e.link)") {
                        Zeile(titel: "Link im Messenger teilen", untertitel: "gültig bis \(Zeit.tagKurz(e.gueltigBis))", symbol: "paperplane")
                    }
                    ShareLink(item: e.antrag) {
                        Zeile(titel: "Mitgliedsantrag als Link", untertitel: "für später", symbol: "person.text.rectangle", farbe: .secondary)
                    }
                }
                .tint(.primary)
            }
            Section {
                TextField("Name (optional)", text: $name)
                TextField("Notiz für dich (optional)", text: $notiz)
            }
        }
        .navigationTitle("In die Abteilung einladen")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Fertig") {
                if name.nilWennLeer != nil || notiz.nilWennLeer != nil {
                    m.kontakte.speichern(Kontakt(name: name.nilWennLeer ?? String(localized: "Eingeladen"), ort: String(localized: "Einladung"), notiz: notiz.nilWennLeer))
                }
                nav.zurueck()
            }
        }
        .task {
            do {
                einladung = try await m.kontakte.einladen(m.gliederung)
            } catch {
                fehler = String(localized: "Einladung konnte nicht erstellt werden. Ohne Netz geht das leider nicht.")
            }
        }
    }
}
