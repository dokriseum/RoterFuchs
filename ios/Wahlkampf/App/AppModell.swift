import Foundation
import Observation
import SwiftUI

/// Hält alles, was die Ansichten brauchen. Entspricht dem AppContainer der Android-App.
@MainActor
@Observable
final class AppModell {
    let sitzung: Sitzung
    let abgleich: Abgleich
    let anmeldung: Anmeldung
    let netz: Netzbeobachter
    let standort = Standort()
    let demo: Demo?
    let ablage: Ablage
    let aktionen: AktionenRepository
    let material: MaterialRepository
    let orte: OrteRepository
    let anliegen: AnliegenRepository
    let haustuer: HaustuerRepository
    let plakate: PlakatRepository
    let konto: KontoRepository
    let nachrichten: NachrichtenRepository
    let kontakte: KontakteRepository

    var ich: Ich?
    var darstellung: Darstellung {
        didSet { UserDefaults.standard.set(darstellung.rawValue, forKey: "darstellung") }
    }
    var visitenkarte: Visitenkarte {
        didSet { ablage.schreiben(visitenkarte, "visitenkarte", schutz: .voll) }
    }

    init(demo: @MainActor (Sitzung) -> Demo?) {
        let ablage = Ablage.standard
        let netzTransport = NetzTransport()
        let sitzung = Sitzung(tresor: Schluesselbund(), erneuerer: OidcErneuerer(transport: netzTransport))
        let d = demo(sitzung)
        let transport = d?.transport(netzTransport) ?? netzTransport
        let api = Api(basis: Konfiguration.api, tokens: sitzung, transport: transport)
        let abgleich = Abgleich(ablage: ablage)

        self.ablage = ablage
        self.sitzung = sitzung
        self.demo = d
        self.abgleich = abgleich
        anmeldung = Anmeldung(issuer: Konfiguration.issuer, sitzung: sitzung, transport: netzTransport)
        netz = Netzbeobachter()
        aktionen = AktionenRepository(api: api, ablage: ablage, abgleich: abgleich)
        material = MaterialRepository(api: api)
        orte = OrteRepository(api: api)
        anliegen = AnliegenRepository(api: api, abgleich: abgleich)
        haustuer = HaustuerRepository(api: api, ablage: ablage, abgleich: abgleich)
        plakate = PlakatRepository(api: api, abgleich: abgleich)
        konto = KontoRepository(api: api)
        nachrichten = NachrichtenRepository(api: api)
        kontakte = KontakteRepository(api: api, ablage: ablage)
        darstellung = UserDefaults.standard.string(forKey: "darstellung").flatMap(Darstellung.init) ?? .SYSTEM
        visitenkarte = ablage.lesen(Visitenkarte.self, "visitenkarte") ?? Visitenkarte(name: "")

        netz.wiederDa = { [abgleich] in abgleich.anstossen() }
        sitzung.beimAbmelden = { [weak self] in self?.aufraeumen() }
    }

    var gliederung: String { sitzung.gliederungId ?? "" }

    /// Rolle in der gewählten Gliederung, sonst die erste
    var rolle: RollenZuordnung? {
        ich?.rollen.first { $0.gliederungId == sitzung.gliederungId } ?? ich?.rollen.first
    }

    func ichLaden(neu: Bool = false) async {
        if let i = try? await konto.ich(neuLaden: neu) { ich = i }
    }

    var schema: ColorScheme? {
        switch darstellung {
        case .SYSTEM: nil
        case .HELL: .light
        case .DUNKEL: .dark
        }
    }

    /// Abmelden räumt alles weg, was auf dem Gerät liegt. Auch Kontakte und die Warteschlange.
    private func aufraeumen() {
        ich = nil
        konto.vergessen()
        abgleich.vergessen()
        ablage.alles()
        kontakte.neuLaden()
        visitenkarte = Visitenkarte(name: "")
    }
}
