import Observation
import SwiftUI

enum Reiter: Hashable, CaseIterable {
    case heute, karte, aktionen, kontakte, mehr
}

/// Alle Ziele innerhalb der Reiter, wie die Routen in WahlkampfApp.kt
enum Ziel: Hashable {
    case aktion(String)
    case angemeldet(aktion: String, schicht: String)
    case strichliste(String)
    case materialAusleihen(aktion: String?)
    case nachbereitung(aktion: String, titel: String)
    case spontan
    case wahlkreis
    case plakatSetzen
    case plakat(String, neu: Bool = false)
    case abhaengen
    case material
    case haustuer
    case laufroute(String)
    case tuer(route: String, tuer: String)
    case leitfaden(String)
    case anliegen(Quelle)
    case weiterleiten(String)
    case abgleich
    case visitenkarte
    case teilen
    case einladen
    case benachrichtigungen
    case konto
    case standorte
    case bewerten(Entwurf)
    case gliederung
}

/// Vorbelegung fürs Bewerten, wenn man von der Karte kommt
struct Entwurf: Hashable {
    var name = ""
    var ort: Ort?
    var typ: OrtTyp = .INFOSTAND
}

@MainActor
@Observable
final class Navigation {
    var reiter: Reiter = .heute
    var pfade: [Reiter: [Ziel]] = [:]

    func pfad(_ r: Reiter) -> Binding<[Ziel]> {
        Binding(get: { self.pfade[r] ?? [] }, set: { self.pfade[r] = $0 })
    }

    func zeige(_ z: Ziel) { pfade[reiter, default: []].append(z) }

    func zurueck() { _ = pfade[reiter]?.popLast() }

    /// das oberste Ziel durch ein anderes ersetzen, wie popUpTo inclusive
    func ersetzen(_ z: Ziel) {
        zurueck()
        zeige(z)
    }

    /// zurück bis zur Wurzel des Reiters, dann z zeigen
    func neuAb(_ z: Ziel?) {
        pfade[reiter] = z.map { [$0] } ?? []
    }

    func wechseln(_ r: Reiter) { reiter = r }
}
