import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif
import Testing
@testable import Wahlkampf

/// Darf nie ins Netz gehen. Kommt doch etwas an, ist der Demo-Transport kaputt.
private struct KeinNetz: Transport {
    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) {
        throw URLError(.notConnectedToInternet)
    }
}

private struct FesterToken: TokenQuelle {
    let wert: String
    func token() async throws -> String { wert }
}

@MainActor
private func api(_ kennung: String?, server: DemoServer = DemoServer()) -> Api {
    Api(
        basis: URL(string: "http://localhost:8080")!,
        tokens: FesterToken(wert: kennung.map { DemoTransport.praefix + $0 } ?? "fremd"),
        transport: DemoTransport(server: server, weiter: KeinNetz(), gast: { true })
    )
}

@MainActor
@Suite("Offline-Demo")
struct DemoTests {
    @Test func jedeRolleHatEinKonto() async throws {
        for k in testkonten {
            let ich: Ich = try await api(k.kennung).get("api/me")
            #expect(ich.name == k.name)
            #expect(ich.rollen.count == k.rollen.count)
        }
    }

    @Test func fremdesTokenGehtInsNetz() async {
        await #expect(throws: URLError.self) {
            let _: Ich = try await api(nil).get("api/me")
        }
    }

    @Test func exportNurFuerLeitung() async throws {
        await #expect(throws: HttpFehler.self) {
            _ = try await api("tom").roh("GET", "api/plakate/export.csv", [("gliederung", DemoIds.ov)])
        }
        let csv = try await api("helga").roh("GET", "api/plakate/export.csv", [("gliederung", DemoIds.ov)])
        #expect(String(decoding: csv, as: UTF8.self).hasPrefix("nummer;status;breite;laenge;gesetzt_am\n"))
    }

    @Test func werBringtWasNenntDenGegenstand() async throws {
        let l: [Ausgeliehen] = try await api("helga").get("api/aktionen/a-infostand/material")
        #expect(l.map(\.name).sorted() == ["Klapptisch", "Pavillon 3×3 m, rot"])
    }

    @Test func unterstuetzerSiehtNurOeffentliches() async throws {
        let liste: [Aktion] = try await api("tom").get("api/aktionen", [("gliederung", DemoIds.ov)])
        #expect(!liste.isEmpty)
        #expect(liste.allSatisfy { $0.sichtbarkeit == .OEFFENTLICH })
        let mitglied: [Aktion] = try await api("mehmet").get("api/aktionen", [("gliederung", DemoIds.ov)])
        #expect(mitglied.count > liste.count)
    }

    @Test func wartelisteRueckt() async throws {
        let server = DemoServer()
        // Infostand Schicht 1 hat 3 Plätze, Helga und Mehmet sind schon drin
        let a = api("tom", server: server)
        let b = api("jana", server: server)
        let c = api("lea", server: server)
        let _: Aktion = try await a.senden("POST", "api/aktionen/a-infostand/schichten/a-infostand-s1/teilnahme")
        let voll: Aktion = try await b.senden("POST", "api/aktionen/a-infostand/schichten/a-infostand-s1/teilnahme")
        #expect(voll.schichten[0].meinStatus == "WARTELISTE")
        let _: Aktion = try await a.senden("DELETE", "api/aktionen/a-infostand/schichten/a-infostand-s1/teilnahme")
        let nachgerueckt: Aktion = try await b.get("api/aktionen/a-infostand")
        #expect(nachgerueckt.schichten[0].meinStatus == "ANGEMELDET")
        let fremd: Aktion = try await c.get("api/aktionen/a-infostand")
        #expect(fremd.schichten[0].meinStatus == nil)
    }

    @Test func besuchMussZusammenpassen() async throws {
        let a = api("helga")
        let falsch = Besuch(klingeln: 3, geoeffnet: 2, tueren: [AnDerTuer(ergebnis: .GESPRAECH)])
        await #expect(throws: HttpFehler.self) {
            try await a.schicken("POST", "api/haustuer/tueren/tuer-3-4/besuch", body: falsch)
        }
        let richtig = Besuch(klingeln: 3, geoeffnet: 1, tueren: [AnDerTuer(ergebnis: .MATERIAL)])
        try await a.schicken("POST", "api/haustuer/tueren/tuer-3-4/besuch", body: richtig)
        let r: Route = try await a.get("api/haustuer/routen/route-3")
        #expect(r.tueren[3].stand == "1 von 3 offen")
        #expect(r.naechste?.id == "tuer-3-5")
    }

    @Test func gastOhneTokenNurOeffentlich() async throws {
        let a = api(nil)
        let liste: [Aktion] = try await a.get("api/oeffentlich/aktionen", [("gliederung", DemoIds.ov)], mitToken: false)
        #expect(liste.allSatisfy { $0.sichtbarkeit == .OEFFENTLICH && $0.treffpunkt == nil })
        try await a.schicken("POST", "api/oeffentlich/anmeldung",
                             body: GastAnmeldung(schichtId: liste[0].schichten[0].id, vorname: "Ali", kontakt: "ali@beispiel.de", einverstanden: true),
                             mitToken: false)
    }

    @Test func nurKandidierendeSehenDenWahlkreis() async throws {
        let repo = AktionenRepository(api: api("mehmet"), ablage: Ablage(ordner: neuerOrdner()), abgleich: Abgleich(ablage: Ablage(ordner: neuerOrdner())))
        #expect(try await repo.wahlkreis() == nil)
        let lea = AktionenRepository(api: api("lea"), ablage: Ablage(ordner: neuerOrdner()), abgleich: Abgleich(ablage: Ablage(ordner: neuerOrdner())))
        #expect(try await lea.wahlkreis()?.name == "Lichtenberg")
    }
}

func neuerOrdner() -> URL {
    FileManager.default.temporaryDirectory.appendingPathComponent("wahlkampf-test-\(UUID().uuidString)", isDirectory: true)
}
