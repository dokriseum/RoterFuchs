import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif
import Testing
@testable import Wahlkampf

/// spielt Netz und Server, je nach Schalter
private final class Schalter: Transport, @unchecked Sendable {
    private let sperre = NSLock()
    private var _online = false
    private var _antwort = 201
    private var _anfragen: [URLRequest] = []

    var online: Bool {
        get { sperre.withLock { _online } }
        set { sperre.withLock { _online = newValue } }
    }

    var antwort: Int {
        get { sperre.withLock { _antwort } }
        set { sperre.withLock { _antwort = newValue } }
    }

    var anfragen: [URLRequest] { sperre.withLock { _anfragen } }

    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let (an, code) = sperre.withLock { () -> (Bool, Int) in
            _anfragen.append(anfrage)
            return (_online, _antwort)
        }
        guard an else { throw URLError(.notConnectedToInternet) }
        let body = code == 409 ? Data(#"{"id":"p1","gliederungId":"g","format":"A1","traeger":"BAUM","lat":1,"lon":2,"status":"ENTWENDET","gesetztAm":"2026-12-01T10:00:00Z","statusAm":"2026-12-15T14:20:00Z"}"#.utf8) : Data("{}".utf8)
        return (body, HTTPURLResponse(url: anfrage.url!, statusCode: code, httpVersion: nil, headerFields: nil)!)
    }
}

private struct Token: TokenQuelle {
    func token() async throws -> String { "t" }
}

@MainActor
@Suite("Abgleich")
struct AbgleichTests {
    @Test func offlineGemerktUndSpaeterGeschickt() async throws {
        let netz = Schalter()
        let ordner = neuerOrdner()
        let abgleich = Abgleich(ablage: Ablage(ordner: ordner))
        let api = Api(basis: URL(string: "https://api.beispiel.invalid")!, tokens: Token(), transport: netz)
        let plakate = PlakatRepository(api: api, abgleich: abgleich)

        let neu = NeuesPlakat(gliederungId: "g", motivId: nil, format: .A1, traeger: .LATERNE, lat: 52.5, lon: 13.4)
        #expect(try await plakate.setzen(neu) == false)
        #expect(abgleich.wartend.count == 1)

        // überlebt einen Neustart der App
        #expect(Abgleich(ablage: Ablage(ordner: ordner)).wartend.count == 1)

        #expect(await abgleich.abarbeiten() == false)
        #expect(abgleich.wartend.first?.versuche == 1)

        netz.online = true
        #expect(await abgleich.abarbeiten())
        #expect(abgleich.ausstehend.isEmpty)
        #expect(netz.anfragen.last?.url?.path == "/api/plakate")
    }

    @Test func konfliktWartetAufEntscheidung() async throws {
        let netz = Schalter()
        let abgleich = Abgleich(ablage: Ablage(ordner: neuerOrdner()))
        let api = Api(basis: URL(string: "https://api.beispiel.invalid")!, tokens: Token(), transport: netz)
        let plakate = PlakatRepository(api: api, abgleich: abgleich)

        guard case .gemerkt = try await plakate.status("p1", .BESCHAEDIGT) else {
            Issue.record("sollte offline gemerkt werden")
            return
        }
        netz.online = true
        netz.antwort = 409
        _ = await abgleich.abarbeiten()
        #expect(abgleich.konflikte.count == 1)
        #expect(abgleich.wartend.isEmpty)

        netz.antwort = 200
        abgleich.meinerGilt(abgleich.konflikte[0].nr)
        _ = await abgleich.anstossen().value
        #expect(abgleich.ausstehend.isEmpty)
        #expect(netz.anfragen.last?.url?.query == "erzwingen=true")
    }

    @Test func konfliktImOnlineFall() async throws {
        let netz = Schalter()
        netz.online = true
        netz.antwort = 409
        let api = Api(basis: URL(string: "https://api.beispiel.invalid")!, tokens: Token(), transport: netz)
        let plakate = PlakatRepository(api: api, abgleich: Abgleich(ablage: Ablage(ordner: neuerOrdner())))
        guard case let .konflikt(aktuell) = try await plakate.status("p1", .BESCHAEDIGT) else {
            Issue.record("sollte Konflikt sein")
            return
        }
        #expect(aktuell.status == .ENTWENDET)
    }
}
