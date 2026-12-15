import Foundation
import Network
import Observation

/// Meldet, wenn das Netz wiederkommt. Dann läuft der Abgleich los.
@MainActor
@Observable
final class Netzbeobachter {
    private(set) var online = true
    @ObservationIgnored private let monitor = NWPathMonitor()
    @ObservationIgnored var wiederDa: (@MainActor () -> Void)?

    init() {
        monitor.pathUpdateHandler = { [weak self] pfad in
            let jetzt = pfad.status == .satisfied
            Task { @MainActor in
                guard let self else { return }
                let vorher = self.online
                self.online = jetzt
                if jetzt && !vorher { self.wiederDa?() }
            }
        }
        monitor.start(queue: DispatchQueue(label: "netz"))
    }
}
