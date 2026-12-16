import SwiftUI

struct AktionDetailAnsicht: View {
    let id: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var aktion: Aktion?
    @State private var genehmigung: Genehmigung?
    @State private var mitgebracht: [Ausgeliehen] = []
    @State private var fehler: String?
    @State private var kalender = false
    @State private var arbeitet: String?

    var body: some View {
        Laden(wert: aktion, fehler: fehler, nochmal: { Task { await laden() } }) { a in
            inhalt(a)
        }
        .navigationTitle(aktion?.typ.text ?? "")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if aktion != nil {
                ToolbarItem(placement: .primaryAction) {
                    Button { kalender = true } label: { Label("In den Kalender", systemImage: "calendar.badge.plus") }
                }
            }
        }
        .sheet(isPresented: $kalender) {
            if let aktion { KalenderDialog(aktion: aktion) { kalender = false }.ignoresSafeArea() }
        }
        .task { await laden() }
    }

    private func inhalt(_ a: Aktion) -> some View {
        let jetzt = Date.now
        let laeuft = jetzt >= a.beginn.addingTimeInterval(-1800) && jetzt < a.ende
        return List {
            Section {
                VStack(alignment: .leading, spacing: 10) {
                    Text(a.titel).font(.title2.bold())
                    if a.sichtbarkeit != .GLIEDERUNG {
                        Marke(text: a.sichtbarkeit.text, farbe: a.sichtbarkeit == .OEFFENTLICH ? .green : .secondary)
                    }
                    Info(symbol: "clock", text: "\(Zeit.tagKurz(a.beginn)) · \(Zeit.zeitraum(a.beginn, a.ende))")
                    if a.serieId != nil { Info(symbol: "repeat", text: "Jeden \(Zeit.wochentag(a.beginn))") }
                    if let t = a.treffpunkt { Info(symbol: "mappin", text: "Treffpunkt: \(t)") } else if let o = a.ortText { Info(symbol: "mappin", text: o) }
                    if let mat = a.material { Info(symbol: "shippingbox", text: "Material: \(mat)") }
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 4, trailing: 16))
            }
            if let g = genehmigung {
                genehmigungHinweis(g)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            if a.typ == .INFOSTAND && a.binDabei && laeuft {
                HauptKnopf("Strichliste öffnen") { nav.zeige(.strichliste(a.id)) }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            if a.binDabei && jetzt > a.ende {
                Button { nav.zeige(.nachbereitung(aktion: a.id, titel: a.titel)) } label: {
                    Text("Nachbereiten").frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            Section("Schichten") {
                ForEach(a.schichten) { s in schichtZeile(s) }
            }
            if a.typ == .INFOSTAND || !mitgebracht.isEmpty {
                Section("Wer bringt was?") {
                    ForEach(mitgebracht) { g in
                        Label(g.name + (g.anzahl > 1 ? " (\(g.anzahl))" : ""), systemImage: "shippingbox")
                    }
                    NavigationLink("Material ausleihen", value: Ziel.materialAusleihen(aktion: a.id))
                }
            }
        }
    }

    @ViewBuilder
    private func genehmigungHinweis(_ g: Genehmigung) -> some View {
        let bis = g.bis.map { " · bis \(Zeit.tagPunkt($0))" } ?? ""
        switch g.status {
        case "GENEHMIGT": Hinweis(text: "Genehmigt · \(g.behoerde)\nAz. \(g.aktenzeichen ?? "?")\(bis)", art: .ok)
        case "BEANTRAGT": Hinweis(text: "Genehmigung beantragt bei \(g.behoerde)")
        default: Hinweis(text: "Nicht genehmigt! Bitte mit der Koordination sprechen.", art: .warnung)
        }
    }

    private func schichtZeile(_ s: Schicht) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(Zeit.zeitraum(s.beginn, s.ende)).font(.headline)
                Text("\(s.angemeldet) von \(s.plaetze)" + (s.frei == 0 ? " · voll" : "") + (s.warteliste > 0 ? " · \(s.warteliste) warten" : ""))
                    .font(.subheadline).foregroundStyle(.secondary)
            }
            Spacer()
            Group {
                switch s.meinStatus {
                case "ANGEMELDET":
                    Button("Abmelden") { abmelden(s) }.buttonStyle(.bordered).tint(.primary)
                case "WARTELISTE":
                    Button("Von Warteliste") { abmelden(s) }.buttonStyle(.bordered).tint(.primary)
                default:
                    if s.frei > 0 {
                        Button("Anmelden") { anmelden(s) }.buttonStyle(.borderedProminent)
                    } else {
                        Button("Warteliste") { anmelden(s) }.buttonStyle(.bordered).tint(.primary)
                    }
                }
            }
            .controlSize(.small)
            .disabled(arbeitet == s.id)
        }
    }

    private func laden() async {
        do {
            let a = try await m.aktionen.eine(id)
            aktion = a
            fehler = nil
            if a.typ == .INFOSTAND { genehmigung = await m.aktionen.genehmigung(id) }
            mitgebracht = (try? await m.material.zurAktion(id)) ?? []
        } catch {
            fehler = fehlerText(error, "Aktion nicht gefunden")
        }
    }

    private func anmelden(_ s: Schicht) {
        arbeitet = s.id
        Task {
            defer { arbeitet = nil }
            do {
                let neu = try await m.aktionen.anmelden(id, s.id)
                aktion = neu
                fehler = nil
                if neu.schichten.first(where: { $0.id == s.id })?.meinStatus == "ANGEMELDET" {
                    nav.zeige(.angemeldet(aktion: id, schicht: s.id))
                }
            } catch {
                fehler = String(localized: "Anmelden ging nicht, bist du online?")
            }
        }
    }

    private func abmelden(_ s: Schicht) {
        arbeitet = s.id
        Task {
            defer { arbeitet = nil }
            do {
                aktion = try await m.aktionen.abmelden(id, s.id)
                Erinnerung.weg(id, s.id)
            } catch {
                fehler = fehlerText(error, "Abmelden ging nicht.")
            }
        }
    }
}

private struct Info: View {
    let symbol: String
    let text: String

    var body: some View {
        Label {
            Text(text).font(.subheadline)
        } icon: {
            Image(systemName: symbol).foregroundStyle(.secondary)
        }
    }
}
