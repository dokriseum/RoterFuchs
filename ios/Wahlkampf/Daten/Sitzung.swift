import Foundation
import Observation

/// Was nach der Anmeldung im Schlüsselbund liegt
struct Tokens: Codable, Hashable, Sendable {
    var access: String
    var refresh: String?
    var ablauf: Date
    var idToken: String?
    /// Token-Endpunkt aus der Discovery, gebraucht fürs Erneuern
    var endpunkt: URL?
}

/// Ablage für Geheimnisse. Unter iOS der Schlüsselbund, in den Tests ein Wörterbuch.
protocol Tresor: Sendable {
    func lesen(_ name: String) -> Data?
    func schreiben(_ name: String, _ daten: Data?)
}

/// Holt mit dem Refresh-Token ein neues Access-Token
protocol Erneuerer: Sendable {
    func erneuern(_ alt: Tokens) async throws -> Tokens
}

struct Abgemeldet: Error {}

/// Hält Tokens und gewählte Gliederung, wie Sitzung.kt mit AuthState
@MainActor
@Observable
final class Sitzung: TokenQuelle {
    private(set) var angemeldet: Bool
    var gliederungId: String? {
        didSet { tresor.schreiben("gliederung", gliederungId.map { Data($0.utf8) }) }
    }

    @ObservationIgnored private var tokens: Tokens?
    @ObservationIgnored private let tresor: Tresor
    @ObservationIgnored private let erneuerer: Erneuerer
    @ObservationIgnored private var laufend: Task<Tokens, Error>?
    /// wird beim Abmelden aufgerufen, damit auch Zwischenspeicher und Ablage leer werden
    @ObservationIgnored var beimAbmelden: (@MainActor () -> Void)?

    init(tresor: Tresor, erneuerer: Erneuerer) {
        self.tresor = tresor
        self.erneuerer = erneuerer
        let t = tresor.lesen("tokens").flatMap { try? Json.lesen(Tokens.self, $0) }
        tokens = t
        angemeldet = t != nil
        gliederungId = tresor.lesen("gliederung").flatMap { String(data: $0, encoding: .utf8) }
    }

    func speichern(_ neu: Tokens) {
        tokens = neu
        tresor.schreiben("tokens", try? Json.schreiben(neu))
        angemeldet = true
    }

    func abmelden() {
        laufend?.cancel()
        laufend = nil
        tokens = nil
        tresor.schreiben("tokens", nil)
        gliederungId = nil
        angemeldet = false
        beimAbmelden?()
    }

    var idToken: String? { tokens?.idToken }

    func token() async throws -> String {
        guard let t = tokens else { throw Abgemeldet() }
        if t.ablauf > Date.now.addingTimeInterval(30) { return t.access }
        guard t.refresh != nil else {
            abmelden()
            throw Abgemeldet()
        }
        // mehrere Aufrufe gleichzeitig teilen sich ein Erneuern
        let lauf: Task<Tokens, Error>
        if let laufend {
            lauf = laufend
        } else {
            lauf = Task { [erneuerer] in try await erneuerer.erneuern(t) }
            laufend = lauf
        }
        do {
            let neu = try await lauf.value
            if laufend == lauf { laufend = nil }
            if tokens != nil { speichern(neu) }
            return neu.access
        } catch {
            if laufend == lauf { laufend = nil }
            // ohne Netz bleibt man angemeldet, nur ein abgelehntes Refresh-Token meldet ab
            if let f = error as? HttpFehler, f.status == 400 || f.status == 401 {
                abmelden()
                throw Abgemeldet()
            }
            throw error
        }
    }
}

/// Tresor im Speicher, für Tests und die Vorschau
final class Speichertresor: Tresor, @unchecked Sendable {
    private var werte: [String: Data] = [:]
    private let schloss = NSLock()

    init() {}

    func lesen(_ name: String) -> Data? {
        schloss.lock()
        defer { schloss.unlock() }
        return werte[name]
    }

    func schreiben(_ name: String, _ daten: Data?) {
        schloss.lock()
        defer { schloss.unlock() }
        werte[name] = daten
    }
}
