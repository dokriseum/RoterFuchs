import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// Der Server hat geantwortet, aber nicht mit 2xx
struct HttpFehler: Error, Sendable {
    let status: Int
    let daten: Data

    var verboten: Bool { status == 403 }
}

extension Error {
    /// kein Netz, Zeitüberschreitung, Server nicht erreichbar. Dann wird offline gemerkt.
    var offline: Bool { self is URLError }

    /// 403: die Rolle darf das nicht sehen
    var verboten: Bool { (self as? HttpFehler)?.status == 403 }
}

/// Holt ein gültiges Access-Token, erneuert es bei Bedarf
protocol TokenQuelle: Sendable {
    func token() async throws -> String
}

/// Schickt eine Anfrage raus. In der Demo-Variante sitzt hier der Offline-Server davor.
protocol Transport: Sendable {
    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse)
}

struct NetzTransport: Transport {
    let session: URLSession

    init() {
        // ephemeral: kein Cache und keine Cookies auf der Platte
        let k = URLSessionConfiguration.ephemeral
        k.timeoutIntervalForRequest = 15
        k.timeoutIntervalForResource = 30
        k.httpCookieAcceptPolicy = .never
        k.urlCache = nil
        session = URLSession(configuration: k)
    }

    func senden(_ anfrage: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let (d, a) = try await session.data(for: anfrage)
        guard let h = a as? HTTPURLResponse else { throw URLError(.badServerResponse) }
        return (d, h)
    }
}

/// Dünne Hülle um HTTP, so wie Api.kt mit Ktor
final class Api: Sendable {
    let basis: URL
    let tokens: TokenQuelle
    let transport: Transport

    init(basis: URL, tokens: TokenQuelle, transport: Transport) {
        self.basis = basis
        self.tokens = tokens
        self.transport = transport
    }

    func roh(
        _ methode: String,
        _ pfad: String,
        _ parameter: [(String, String?)] = [],
        body: Data? = nil,
        mitToken: Bool = true
    ) async throws -> Data {
        var url = basis.appendingPathComponent(pfad)
        let liste = parameter.compactMap { p in p.1.map { URLQueryItem(name: p.0, value: $0) } }
        if !liste.isEmpty, var teile = URLComponents(url: url, resolvingAgainstBaseURL: false) {
            teile.queryItems = liste
            url = teile.url ?? url
        }
        var r = URLRequest(url: url)
        r.httpMethod = methode
        r.setValue("application/json", forHTTPHeaderField: "Accept")
        if let body {
            r.httpBody = body
            r.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        if mitToken {
            r.setValue("Bearer \(try await tokens.token())", forHTTPHeaderField: "Authorization")
        }
        let (daten, antwort) = try await transport.senden(r)
        guard (200..<300).contains(antwort.statusCode) else {
            throw HttpFehler(status: antwort.statusCode, daten: daten)
        }
        return daten
    }

    func get<T: Decodable>(_ pfad: String, _ parameter: [(String, String?)] = [], mitToken: Bool = true) async throws -> T {
        try Json.lesen(T.self, try await roh("GET", pfad, parameter, mitToken: mitToken))
    }

    func senden<T: Decodable>(_ methode: String, _ pfad: String, _ parameter: [(String, String?)] = [], body: some Encodable) async throws -> T {
        try Json.lesen(T.self, try await roh(methode, pfad, parameter, body: try Json.schreiben(body)))
    }

    func senden<T: Decodable>(_ methode: String, _ pfad: String, _ parameter: [(String, String?)] = []) async throws -> T {
        try Json.lesen(T.self, try await roh(methode, pfad, parameter))
    }

    /// ohne Antwort, die interessiert hier nicht
    func schicken(_ methode: String, _ pfad: String, _ parameter: [(String, String?)] = [], body: (some Encodable)? = Optional<Leerer>.none, mitToken: Bool = true) async throws {
        _ = try await roh(methode, pfad, parameter, body: try body.map { try Json.schreiben($0) }, mitToken: mitToken)
    }
}

/// Platzhalter für Aufrufe ohne Body
struct Leerer: Codable, Sendable {}
