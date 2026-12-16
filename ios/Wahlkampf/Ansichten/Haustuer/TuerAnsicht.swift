import SwiftUI

/// so groß ist auch in der Platte kein Eingang
private let maxKlingeln = 200

/// Wo man gerade im Haus ist. Türen und Fragen zählen ab 0.
private enum TuerSchritt: Equatable {
    case zaehlen
    case anTuer(Int)
    case gespraech(tuer: Int, frage: Int)
}

/// Ein Haus besuchen: erst zählen, wie viele Haushalte es hat und wie viele
/// aufgemacht haben, dann für jede offene Tür das Ergebnis, bei einem Gespräch
/// mit den Fragen der Kampagne.
struct TuerAnsicht: View {
    let routeId: String
    let tuerId: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var schritt = TuerSchritt.zaehlen
    @State private var klingeln = 1
    @State private var geoeffnet = 0
    @State private var tueren: [AnDerTuer] = []
    @State private var antworten: [String: String] = [:]
    @State private var bereit = false
    @State private var speichert = false

    private var route: Route? { m.haustuer.ausSpeicher(routeId) }
    private var tuer: Tuer? { route?.tueren.first { $0.id == tuerId } }
    private var fragen: [Frage] { route.map { m.haustuer.fragen($0.kampagneId) } ?? [] }

    var body: some View {
        Group {
            if let r = route, let t = tuer {
                switch schritt {
                case .zaehlen: haus(r, t)
                case .anTuer(let i): anTuer(i)
                case .gespraech(let i, let f): frage(i, f)
                }
            } else {
                ContentUnavailableView("Route nicht geladen", systemImage: "door.left.hand.closed")
            }
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(tuer?.adresse ?? "")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(schritt != .zaehlen)
        .toolbar {
            if schritt != .zaehlen {
                ToolbarItem(placement: .cancellationAction) {
                    Button { zurueck() } label: { Label("Zurück", systemImage: "chevron.backward") }
                }
            }
        }
        .animation(.default, value: schritt)
        .onAppear {
            guard !bereit, let t = tuer else { return }
            bereit = true
            klingeln = max(t.klingeln, 1)
            geoeffnet = t.geoeffnet ?? 0
        }
    }

    // MARK: Zählen

    private func haus(_ r: Route, _ t: Tuer) -> some View {
        let nr = (r.tueren.firstIndex { $0.id == t.id } ?? 0) + 1
        return ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("Haus \(nr) von \(r.tueren.count)").font(.subheadline).foregroundStyle(.secondary)
                Text("Wer hat aufgemacht?").font(.title2.bold())
                Menge(titel: "Haushalte im Haus", hilfe: "Klingeln am Schild zählen", wert: klingeln, minimum: 1, maximum: maxKlingeln) {
                    klingeln = $0
                    geoeffnet = min(geoeffnet, klingeln)
                }
                Menge(titel: "Davon aufgemacht", hilfe: "0, wenn niemand da war", wert: geoeffnet, minimum: 0, maximum: klingeln) { geoeffnet = $0 }
                Hinweis(text: "Gespeichert werden nur Zahlen. Keine Namen, keine Wohnung. Beim Übertragen fassen wir mindestens 5 Haushalte zusammen.", art: .ok)
            }
            .padding(.horizontal, 20)
            .padding(.top, 8)
        }
        .untenKnopf {
            HauptKnopf(geoeffnet == 0 ? "Speichern, niemand da" : "Weiter zu Tür 1 von \(geoeffnet)", laedt: speichert) {
                tueren = []
                antworten = [:]
                if geoeffnet == 0 { speichern() } else { schritt = .anTuer(0) }
            }
            Button("Haus überspringen") { nav.zurueck() }.frame(maxWidth: .infinity).padding(.vertical, 4)
        }
    }

    // MARK: An der Tür

    private func anTuer(_ i: Int) -> some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 6) {
                    Text("Tür \(i + 1) von \(geoeffnet)").font(.subheadline).foregroundStyle(.secondary)
                    Text("Was ist passiert?").font(.title2.bold())
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 4, trailing: 16))
            }
            Section {
                ForEach(Ergebnis.allCases, id: \.self) { e in
                    Button { waehlen(e, tuer: i) } label: {
                        HStack(spacing: 16) {
                            Symbol(name: symbol(e), farbe: e == .GESPRAECH ? .rot : .primary)
                            Text(e.text).font(.headline)
                            Spacer()
                        }
                        .frame(minHeight: 48)
                    }
                    .tint(.primary)
                    .disabled(speichert)
                }
            } footer: {
                Text("Nach „Gespräch“ kommen die Fragen der Kampagne.")
            }
        }
    }

    private func symbol(_ e: Ergebnis) -> String {
        switch e {
        case .GESPRAECH: "bubble.left"
        case .MATERIAL: "shippingbox"
        case .KEIN_INTERESSE: "xmark"
        }
    }

    // MARK: Fragen

    private func frage(_ tuer: Int, _ nr: Int) -> some View {
        let f = fragen[nr]
        return List {
            Section {
                VStack(alignment: .leading, spacing: 6) {
                    Text("Tür \(tuer + 1) · Frage \(nr + 1) von \(fragen.count)").font(.subheadline).foregroundStyle(.secondary)
                    Text(f.text).font(.title2.bold())
                    Text("Eine Antwort").font(.footnote).foregroundStyle(.secondary)
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 4, trailing: 16))
            }
            Section {
                ForEach(f.antworten, id: \.self) { a in
                    Button { antworten[f.id] = a } label: {
                        HStack {
                            Text(a)
                            Spacer()
                            Image(systemName: antworten[f.id] == a ? "largecircle.fill.circle" : "circle")
                                .foregroundStyle(antworten[f.id] == a ? Color.rot : Color.secondary)
                        }
                        .frame(minHeight: 36)
                    }
                    .tint(.primary)
                    .accessibilityAddTraits(antworten[f.id] == a ? .isSelected : [])
                }
            } footer: {
                if f.vonAbteilung { Text("Diese Frage kommt von eurer Abteilung") }
            }
        }
        .untenKnopf {
            // Antwort ist freiwillig, also auch ohne Auswahl weiter
            HauptKnopf("Weiter", laedt: speichert) {
                if nr == fragen.count - 1 { fertig(.GESPRAECH) } else { schritt = .gespraech(tuer: tuer, frage: nr + 1) }
            }
        }
    }

    // MARK: Ablauf

    private func waehlen(_ e: Ergebnis, tuer i: Int) {
        if e == .GESPRAECH && !fragen.isEmpty { schritt = .gespraech(tuer: i, frage: 0) } else { fertig(e) }
    }

    private func fertig(_ e: Ergebnis) {
        tueren.append(AnDerTuer(ergebnis: e, antworten: e == .GESPRAECH ? antworten : [:]))
        antworten = [:]
        if tueren.count == geoeffnet { speichern() } else { schritt = .anTuer(tueren.count) }
    }

    private func zurueck() {
        switch schritt {
        case .zaehlen: nav.zurueck()
        case .anTuer(0): schritt = .zaehlen
        case .anTuer(let i):
            // die Tür davor nochmal neu erfassen
            tueren = Array(tueren.prefix(i - 1))
            antworten = [:]
            schritt = .anTuer(i - 1)
        case .gespraech(let t, 0): schritt = .anTuer(t)
        case .gespraech(let t, let f): schritt = .gespraech(tuer: t, frage: f - 1)
        }
    }

    private func speichern() {
        speichert = true
        Task {
            await m.haustuer.besuchen(routeId, tuerId, Besuch(klingeln: klingeln, geoeffnet: geoeffnet, tueren: tueren))
            speichert = false
            nav.zurueck()
        }
    }
}

/// Zahl mit Minus und Plus, Knöpfe groß genug für den Daumen
private struct Menge: View {
    let titel: String
    let hilfe: String
    let wert: Int
    let minimum: Int
    let maximum: Int
    let aendern: (Int) -> Void

    var body: some View {
        HStack(spacing: 8) {
            VStack(alignment: .leading, spacing: 2) {
                Text(titel).font(.headline)
                Text(hilfe).font(.footnote).foregroundStyle(.secondary)
            }
            Spacer()
            knopf("minus", "\(titel) weniger", wert > minimum) { aendern(wert - 1) }
            Text("\(wert)")
                .font(.title.bold())
                .monospacedDigit()
                .frame(minWidth: 40)
                .contentTransition(.numericText())
                // VoiceOver: Zahl mit Wischen hoch und runter ändern
                .accessibilityLabel(titel)
                .accessibilityValue("\(wert)")
                .accessibilityHint(hilfe)
                .accessibilityAdjustableAction { r in
                    switch r {
                    case .increment: if wert < maximum { aendern(wert + 1) }
                    case .decrement: if wert > minimum { aendern(wert - 1) }
                    @unknown default: break
                    }
                }
            knopf("plus", "\(titel) mehr", wert < maximum) { aendern(wert + 1) }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
        .accessibilityElement(children: .contain)
    }

    private func knopf(_ symbol: String, _ text: String, _ aktiv: Bool, _ aktion: @escaping () -> Void) -> some View {
        Button(action: aktion) {
            Image(systemName: symbol).font(.title3.weight(.medium)).frame(width: 44, height: 44)
        }
        .buttonStyle(.plain)
        .foregroundStyle(aktiv ? Color.primary : Color.secondary.opacity(0.5))
        .overlay(Circle().strokeBorder(Color(.separator), lineWidth: 1))
        .contentShape(Circle())
        .disabled(!aktiv)
        .accessibilityLabel(text)
    }
}
