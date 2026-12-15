import Foundation
import Testing
@testable import Wahlkampf
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// antwortet auf jede Anfrage mit demselben Status und zählt mit
private final class Zaehler: Transport, @unchecked Sendable {
    let status: Int
    let antwort: String
    private(set) var anfragen: [URLRequest] = []
    private let schloss = NSLock()

    init(_ status: Int, _ antwort: String) {
        self.status = status
        self.antwort = antwort
    }

    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) {
        schloss.withLock { anfragen.append(anfrage) }
        try await Task.sleep(for: .milliseconds(20))
        return (Data(antwort.utf8), HTTPURLResponse(url: anfrage.url!, statusCode: status, httpVersion: nil, headerFields: nil)!)
    }
}

private struct KeinNetz: Transport {
    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) { throw URLError(.notConnectedToInternet) }
}

private let endpunkt = URL(string: "https://login.example/token")!

@MainActor
struct SitzungTests {
    func abgelaufen() -> Tokens {
        Tokens(access: "alt", refresh: "r1", ablauf: .now.addingTimeInterval(-10), idToken: "id", endpunkt: endpunkt)
    }

    @Test func gueltigesTokenOhneNetz() async throws {
        let s = Sitzung(tresor: Speichertresor(), erneuerer: OidcErneuerer(transport: KeinNetz()))
        s.speichern(Tokens(access: "a", refresh: nil, ablauf: .now.addingTimeInterval(600)))
        #expect(try await s.token() == "a")
    }

    @Test func erneuertNurEinmalBeiGleichzeitigenAufrufen() async throws {
        let netz = Zaehler(200, #"{"access_token":"neu","expires_in":300,"refresh_token":"r2"}"#)
        let tresor = Speichertresor()
        let s = Sitzung(tresor: tresor, erneuerer: OidcErneuerer(transport: netz))
        s.speichern(abgelaufen())
        async let a = s.token()
        async let b = s.token()
        let (x, y) = try await (a, b)
        #expect(x == "neu" && y == "neu")
        #expect(netz.anfragen.count == 1)
        let body = String(data: netz.anfragen[0].httpBody ?? Data(), encoding: .utf8) ?? ""
        #expect(body.contains("grant_type=refresh_token"))
        #expect(body.contains("refresh_token=r1"))
        // nach einem Neustart ist das neue Token da, das id_token bleibt
        let wieder = Sitzung(tresor: tresor, erneuerer: OidcErneuerer(transport: KeinNetz()))
        #expect(try await wieder.token() == "neu")
        #expect(wieder.idToken == "id")
    }

    @Test func abgelehntesRefreshMeldetAb() async {
        let s = Sitzung(tresor: Speichertresor(), erneuerer: OidcErneuerer(transport: Zaehler(400, #"{"error":"invalid_grant"}"#)))
        s.gliederungId = "g"
        s.speichern(abgelaufen())
        var aufgeraeumt = false
        s.beimAbmelden = { aufgeraeumt = true }
        await #expect(throws: Abgemeldet.self) { try await s.token() }
        #expect(!s.angemeldet)
        #expect(s.gliederungId == nil)
        #expect(aufgeraeumt)
    }

    @Test func ohneNetzBleibtManAngemeldet() async {
        let s = Sitzung(tresor: Speichertresor(), erneuerer: OidcErneuerer(transport: KeinNetz()))
        s.speichern(abgelaufen())
        await #expect(throws: URLError.self) { try await s.token() }
        #expect(s.angemeldet)
    }

    @Test func formularKodiertSonderzeichen() {
        let d = Oidc.formular([("redirect_uri", Oidc.rueckweg), ("x", "a b+c")])
        #expect(String(data: d, encoding: .utf8) == "redirect_uri=de.roterfuchs.wahlkampf%3A%2Foauth2redirect&x=a%20b%2Bc")
    }
}
