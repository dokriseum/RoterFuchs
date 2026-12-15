import AuthenticationServices
import CryptoKit
import Foundation

/// Login über Keycloak mit Authorization Code und PKCE (S256), wie AppAuth unter Android.
/// Den Browser öffnet die Ansicht über WebAuthenticationSession, hier entstehen URL und Tokens.
@MainActor
final class Anmeldung {
    private let issuer: URL
    private let sitzung: Sitzung
    private let transport: Transport
    private var konfig: OidcKonfig?
    private var verifier: String?
    private var zustand: String?

    init(issuer: URL, sitzung: Sitzung, transport: Transport) {
        self.issuer = issuer
        self.sitzung = sitzung
        self.transport = transport
    }

    func url(passkey: Bool) async throws -> URL {
        let k: OidcKonfig
        if let konfig { k = konfig } else { k = try await Oidc.konfiguration(issuer, transport) }
        konfig = k
        let v = Self.zufall(32)
        let z = Self.zufall(16)
        verifier = v
        zustand = z
        var teile = URLComponents(url: k.authorization_endpoint, resolvingAgainstBaseURL: false)!
        var felder = [
            URLQueryItem(name: "response_type", value: "code"),
            URLQueryItem(name: "client_id", value: Oidc.clientId),
            URLQueryItem(name: "redirect_uri", value: Oidc.rueckweg),
            URLQueryItem(name: "scope", value: Oidc.scope),
            URLQueryItem(name: "state", value: z),
            URLQueryItem(name: "code_challenge", value: Self.challenge(v)),
            URLQueryItem(name: "code_challenge_method", value: "S256"),
        ]
        // Keycloak zeigt dann direkt die Passkey-Abfrage, wenn im Realm eingerichtet
        if passkey { felder.append(URLQueryItem(name: "acr_values", value: "passkey")) }
        teile.queryItems = felder
        return teile.url!
    }

    func abschliessen(_ rueckruf: URL) async throws {
        let werte = URLComponents(url: rueckruf, resolvingAgainstBaseURL: false)?.queryItems ?? []
        func wert(_ n: String) -> String? { werte.first { $0.name == n }?.value }
        defer { verifier = nil; zustand = nil }
        if let f = wert("error") { throw AnmeldeFehler.server(wert("error_description") ?? f) }
        guard let code = wert("code"), let v = verifier, let k = konfig, wert("state") == zustand else {
            throw AnmeldeFehler.abgebrochen
        }
        let t = try await Oidc.eintauschen(code, verifier: v, konfig: k, transport)
        sitzung.speichern(t)
    }

    /// base64url ohne Auffüllung aus Zufallsbytes
    static func zufall(_ bytes: Int) -> String {
        var d = Data(count: bytes)
        _ = d.withUnsafeMutableBytes { SecRandomCopyBytes(kSecRandomDefault, bytes, $0.baseAddress!) }
        return base64url(d)
    }

    static func challenge(_ verifier: String) -> String {
        base64url(Data(SHA256.hash(data: Data(verifier.utf8))))
    }

    static func base64url(_ d: Data) -> String {
        d.base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}

enum AnmeldeFehler: LocalizedError {
    case abgebrochen
    case server(String)

    var errorDescription: String? {
        switch self {
        case .abgebrochen: "Anmeldung abgebrochen"
        case .server(let t): t
        }
    }
}
