import MapKit
import SwiftUI

struct PlakatStatusAnsicht: View {
    let id: String
    let neu: Bool
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var plakat: Plakat?
    @State private var motiv: Motiv?
    @State private var meldung: String?
    @State private var meldungArt = HinweisArt.ok
    @State private var fehler: String?

    var body: some View {
        Laden(wert: plakat, fehler: fehler) { p in
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if let meldung { Hinweis(text: meldung, art: meldungArt) }
                    Map(initialPosition: .region(MKCoordinateRegion(center: CLLocationCoordinate2D(latitude: p.lat, longitude: p.lon), latitudinalMeters: 300, longitudinalMeters: 300)), interactionModes: []) {
                        Annotation("", coordinate: CLLocationCoordinate2D(latitude: p.lat, longitude: p.lon), anchor: .center) { PlakatPunkt(status: p.status) }
                    }
                    .frame(height: 140)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    HStack(spacing: 10) {
                        Marke(text: p.status.text, farbe: p.status.farbe)
                        if let motiv { Text(motiv.name).font(.subheadline).foregroundStyle(.secondary) }
                        Text("\(p.format.text) · \(p.traeger.text)").font(.subheadline).foregroundStyle(.secondary)
                    }
                    Text(verlauf(p)).font(.footnote).foregroundStyle(.secondary)
                    Text("Status ändern").font(.headline).padding(.top, 8)
                    LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                        ForEach(PlakatStatus.allCases, id: \.self) { s in kachel(s, an: s == p.status) }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 16)
            }
            .background(Color(.systemGroupedBackground))
        }
        .navigationTitle(plakat.map { "Plakat #\($0.nummer)" } ?? String(localized: "Plakat"))
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf { HauptKnopf("Fertig") { nav.zurueck() } }
        .task {
            if neu { meldung = String(localized: "Gespeichert. Das Plakat ist für deine Abteilung sichtbar.") }
            do {
                let p = try await m.plakate.eins(id)
                plakat = p
                motiv = (try? await m.plakate.motive())?.first { $0.id == p.motivId }
            } catch {
                fehler = fehlerText(error, "Plakat nicht gefunden.")
            }
        }
    }

    private func verlauf(_ p: Plakat) -> String {
        let geprueft = Zeit.gleicherTag(p.statusAm, .now) ? String(localized: "heute") : Zeit.datumKurz(p.statusAm)
        var t = "Gesetzt am \(Zeit.datumKurz(p.gesetztAm))"
        if let n = p.gesetztVonName?.split(separator: " ").first { t += " von \(n)" }
        return t + " · zuletzt geprüft \(geprueft)"
    }

    private func kachel(_ s: PlakatStatus, an: Bool) -> some View {
        Button { aendern(s) } label: {
            VStack(spacing: 8) {
                Image(systemName: s.symbol + ".circle").font(.title2).foregroundStyle(s.farbe)
                Text(s.text).font(.subheadline.weight(.medium))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(an ? Color.primary : Color(.separator), lineWidth: an ? 2 : 1))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(an ? .isSelected : [])
    }

    private func aendern(_ s: PlakatStatus) {
        guard let alt = plakat else { return }
        Task {
            do {
                switch try await m.plakate.status(id, s) {
                case .gespeichert(let p):
                    plakat = p
                    meldung = nil
                case .gemerkt:
                    var p = alt
                    p.status = s
                    plakat = p
                    meldung = String(localized: "Kein Netz. Wird übertragen, sobald du online bist.")
                    meldungArt = .info
                case .konflikt(let aktuell):
                    plakat = aktuell
                    meldung = String(localized: "Jemand hat das Plakat um \(Zeit.uhrzeitGenau(aktuell.statusAm)) schon als „\(aktuell.status.text)“ gemeldet.")
                    meldungArt = .warnung
                }
            } catch {
                meldung = fehlerText(error, "Ändern ging nicht.")
                meldungArt = .warnung
            }
        }
    }
}
