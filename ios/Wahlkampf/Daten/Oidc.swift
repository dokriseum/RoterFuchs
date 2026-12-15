import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// Felder aus /.well-known/openid-configuration, die wir brauchen
struct OidcKonfig: Codable, Hashable, Sendable {
    var authorization_endpoint: URL
    var token_endpoint: URL
    var end_session_endpoint: URL?
}

/// Antwort des Token-Endpunkts nach RFC 6749
struct TokenAntwort: Codable, Sendable {
    var access_token: String
    var expires_in: Double?
    var refresh_token: String?
    var id_token: String?

    func tokens(_ endpunkt: URL, alt: Tokens? = nil, jetzt: Date = .now) -> Tokens {
        Tokens(
            access: access_token,
            // Keycloak schickt beim Erneuern ein neues Refresh-Token, andere Server nicht immer
            refresh: refresh_token ?? alt?.refresh,
            ablauf: jetzt.addingTimeInterval(expires_in ?? 300),
            idToken: id_token ?? alt?.idToken,
            endpunkt: endpunkt
        )
    }
}

enum Oidc {
    static let clientId = "wahlkampf-app"
    static let schema = "de.roterfuchs.wahlkampf"
    static let rueckweg = "de.roterfuchs.wahlkampf:/oauth2redirect"
    static let scope = "openid profile email offline_access"

    static func konfiguration(_ issuer: URL, _ transport: Transport) async throws -> OidcKonfig {
        let url = issuer.appendingPathComponent(".well-known/openid-configuration")
        var r = URLRequest(url: url)
        r.setValue("application/json", forHTTPHeaderField: "Accept")
        let (d, a) = try await transport.senden(r)
        guard (200..<300).contains(a.statusCode) else { throw HttpFehler(status: a.statusCode, daten: d) }
        return try JSONDecoder().decode(OidcKonfig.self, from: d)
    }

    /// application/x-www-form-urlencoded, nur unreservierte Zeichen bleiben stehen
    static func formular(_ felder: [(String, String)]) -> Data {
        var erlaubt = CharacterSet.alphanumerics
        erlaubt.insert(charactersIn: "-._~")
        let text = felder.map { k, v in
            "\(k.addingPercentEncoding(withAllowedCharacters: erlaubt) ?? k)=\(v.addingPercentEncoding(withAllowedCharacters: erlaubt) ?? v)"
        }.joined(separator: "&")
        return Data(text.utf8)
    }

    static func tokenHolen(_ endpunkt: URL, _ felder: [(String, String)], _ transport: Transport, alt: Tokens? = nil) async throws -> Tokens {
        var r = URLRequest(url: endpunkt)
        r.httpMethod = "POST"
        r.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        r.setValue("application/json", forHTTPHeaderField: "Accept")
        r.httpBody = formular(felder)
        let (d, a) = try await transport.senden(r)
        guard (200..<300).contains(a.statusCode) else { throw HttpFehler(status: a.statusCode, daten: d) }
        return try JSONDecoder().decode(TokenAntwort.self, from: d).tokens(endpunkt, alt: alt)
    }

    /// Code gegen Tokens tauschen, mit dem PKCE-Verifier
    static func eintauschen(_ code: String, verifier: String, konfig: OidcKonfig, _ transport: Transport) async throws -> Tokens {
        try await tokenHolen(konfig.token_endpoint, [
            ("grant_type", "authorization_code"),
            ("code", code),
            ("redirect_uri", rueckweg),
            ("client_id", clientId),
            ("code_verifier", verifier),
        ], transport)
    }
}

/// Erneuert über den Token-Endpunkt, der in den Tokens steht
struct OidcErneuerer: Erneuerer {
    let transport: Transport

    func erneuern(_ alt: Tokens) async throws -> Tokens {
        guard let endpunkt = alt.endpunkt, let refresh = alt.refresh else { throw Abgemeldet() }
        return try await Oidc.tokenHolen(endpunkt, [
            ("grant_type", "refresh_token"),
            ("refresh_token", refresh),
            ("client_id", Oidc.clientId),
        ], transport, alt: alt)
    }
}
