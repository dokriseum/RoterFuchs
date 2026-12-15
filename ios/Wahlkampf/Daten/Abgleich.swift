import Foundation
import Observation

/// Etwas, das ohne Netz gespeichert wurde und noch zum Server muss
struct Ausstehend: Codable, Hashable, Sendable, Identifiable {
    var nr: Int
    var art: String
    var ziel: String
    var daten: String = ""
    var erstellt: Date = .now
    var versuche = 0
    var fehler: String?
    /// Antwort des Servers bei 409, der Stand dort
    var konflikt: String?
    /// „Meiner gilt“: nochmal schicken und den Server überschreiben
    var erzwingen = false

    var id: Int { nr }
}

/// Warteschlange für alles, was offline passiert ist. Wer etwas zum Server
/// bringen kann, trägt sich je „art“ in `sender` ein, wie in Abgleich.kt.
@MainActor
@Observable
final class Abgleich {
    typealias Sender = @MainActor (Ausstehend) async throws -> Void

    private(set) var ausstehend: [Ausstehend]
    @ObservationIgnored var sender: [String: Sender] = [:]
    @ObservationIgnored private let ablage: Ablage
    @ObservationIgnored private var laeuft: Task<Bool, Never>?

    init(ablage: Ablage) {
        self.ablage = ablage
        ausstehend = ablage.lesen([Ausstehend].self, "ausstehend") ?? []
    }

    var wartend: [Ausstehend] { ausstehend.filter { $0.konflikt == nil } }
    var konflikte: [Ausstehend] { ausstehend.filter { $0.konflikt != nil } }

    func merken(_ art: String, _ ziel: String, _ daten: String = "") {
        let nr = (ausstehend.map(\.nr).max() ?? 0) + 1
        ausstehend.append(Ausstehend(nr: nr, art: art, ziel: ziel, daten: daten))
        sichern()
    }

    /// startet einen Durchlauf, wenn nicht schon einer läuft
    @discardableResult
    func anstossen() -> Task<Bool, Never> {
        if let laeuft { return laeuft }
        let t = Task { @MainActor in
            let fertig = await abarbeiten()
            self.laeuft = nil
            return fertig
        }
        laeuft = t
        return t
    }

    func meinerGilt(_ nr: Int) {
        aendern(nr) { $0.konflikt = nil; $0.erzwingen = true }
        anstossen()
    }

    func soLassen(_ nr: Int) {
        ausstehend.removeAll { $0.nr == nr }
        sichern()
    }

    func vergessen() {
        ausstehend = []
        sichern()
    }

    /// true, wenn alles durch ist
    func abarbeiten() async -> Bool {
        for e in ausstehend where e.konflikt == nil {
            guard let s = sender[e.art] else { continue }
            do {
                try await s(e)
                ausstehend.removeAll { $0.nr == e.nr }
                sichern()
            } catch let f as HttpFehler {
                if f.status == 409 {
                    aendern(e.nr) { $0.konflikt = String(data: f.daten, encoding: .utf8) ?? "" }
                } else {
                    // 4xx: nochmal senden bringt nichts, der Eintrag bleibt aber sichtbar
                    aendern(e.nr) { $0.versuche += 1; $0.fehler = "\(f.status)" }
                }
            } catch {
                aendern(e.nr) { $0.versuche += 1; $0.fehler = error.offline ? "kein Netz" : "\(error)" }
                return false
            }
        }
        return true
    }

    private func aendern(_ nr: Int, _ wie: (inout Ausstehend) -> Void) {
        guard let i = ausstehend.firstIndex(where: { $0.nr == nr }) else { return }
        wie(&ausstehend[i])
        sichern()
    }

    private func sichern() {
        ablage.schreiben(ausstehend, "ausstehend")
    }
}
