import SwiftUI

/// Einhängepunkt für die Offline-Demo. Nur das Ziel „Wahlkampf Demo“ liefert eine,
/// in der App für den Store ist `Umgebung.demo` immer nil und der Code gar nicht erst drin.
@MainActor
protocol Demo: AnyObject {
    /// beantwortet Anfragen mit Demo-Token selbst, alles andere geht weiter ins Netz
    func transport(_ netz: Transport) -> Transport
    /// zusätzlicher Bereich unter den Anmeldeknöpfen
    func anmeldebereich(ohneKonto: @escaping () -> Void) -> AnyView
}
