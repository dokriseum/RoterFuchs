import SwiftUI

struct Hauptansicht: View {
    @State private var nav = Navigation()

    var body: some View {
        TabView(selection: $nav.reiter) {
            Tab("Heute", systemImage: "house", value: Reiter.heute) {
                Stapel(reiter: .heute) { HeuteAnsicht() }
            }
            Tab("Karte", systemImage: "map", value: Reiter.karte) {
                Stapel(reiter: .karte) { PlakatKarteAnsicht() }
            }
            Tab("Aktionen", systemImage: "calendar", value: Reiter.aktionen) {
                Stapel(reiter: .aktionen) { AktionenAnsicht() }
            }
            Tab("Kontakte", systemImage: "person.2", value: Reiter.kontakte) {
                Stapel(reiter: .kontakte) { KontakteAnsicht() }
            }
            Tab("Mehr", systemImage: "ellipsis.circle", value: Reiter.mehr) {
                Stapel(reiter: .mehr) { MehrAnsicht() }
            }
        }
        .environment(nav)
    }
}

/// NavigationStack je Reiter, die Pfade liegen in Navigation
private struct Stapel<Inhalt: View>: View {
    let reiter: Reiter
    @ViewBuilder let inhalt: () -> Inhalt
    @Environment(Navigation.self) private var nav

    var body: some View {
        NavigationStack(path: nav.pfad(reiter)) {
            inhalt().navigationDestination(for: Ziel.self) { $0.ansicht }
        }
    }
}

extension Ziel {
    @MainActor @ViewBuilder
    var ansicht: some View {
        switch self {
        case .aktion(let id): AktionDetailAnsicht(id: id)
        case .angemeldet(let a, let s): AngemeldetAnsicht(aktionId: a, schichtId: s)
        case .strichliste(let id): StrichlisteAnsicht(aktionId: id)
        case .materialAusleihen(let a): MaterialAusleihenAnsicht(aktion: a)
        case .nachbereitung(let a, let t): NachbereitungAnsicht(id: a, titel: t)
        case .spontan: SpontanAnsicht()
        case .wahlkreis: WahlkreisAnsicht()
        case .plakatSetzen: PlakatSetzenAnsicht()
        case .plakat(let id, let neu): PlakatStatusAnsicht(id: id, neu: neu)
        case .abhaengen: AbhaengenAnsicht()
        case .material: MaterialAnsicht()
        case .haustuer: RouteWaehlenAnsicht()
        case .laufroute(let id): LaufrouteAnsicht(id: id)
        case .tuer(let r, let t): TuerAnsicht(routeId: r, tuerId: t)
        case .leitfaden(let k): LeitfadenAnsicht(kampagne: k)
        case .anliegen(let q): AnliegenAnsicht(quelle: q)
        case .weiterleiten(let id): WeiterleitenAnsicht(id: id)
        case .abgleich: AbgleichAnsicht()
        case .visitenkarte: VisitenkarteAnsicht()
        case .teilen: VisitenkarteTeilenAnsicht()
        case .einladen: EinladenAnsicht()
        case .benachrichtigungen: BenachrichtigungenAnsicht()
        case .konto: KontoAnsicht()
        case .standorte: StandorteAnsicht()
        case .bewerten(let e): BewertenAnsicht(vorgabe: e)
        case .gliederung: GliederungWechselnAnsicht()
        }
    }
}
