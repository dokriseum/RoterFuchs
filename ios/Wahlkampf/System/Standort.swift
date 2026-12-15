import CoreLocation
import Foundation
import Observation

/// Standort nur, solange die App offen ist (When In Use). Kein Verlauf, nichts wird gespeichert.
@MainActor
@Observable
final class Standort: NSObject, @preconcurrency CLLocationManagerDelegate {
    private(set) var letzter: CLLocation?
    private(set) var erlaubt: CLAuthorizationStatus
    @ObservationIgnored private let manager = CLLocationManager()
    @ObservationIgnored private var wartende: [CheckedContinuation<CLLocation?, Never>] = []

    override init() {
        erlaubt = .notDetermined
        super.init()
        erlaubt = manager.authorizationStatus
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }

    var abgelehnt: Bool { erlaubt == .denied || erlaubt == .restricted }

    func fragen() {
        if erlaubt == .notDetermined { manager.requestWhenInUseAuthorization() }
    }

    /// laufend aktualisieren, solange eine Karte offen ist
    func starten() {
        fragen()
        manager.startUpdatingLocation()
    }

    func anhalten() { manager.stopUpdatingLocation() }

    /// ein frischer Standort, nil ohne Erlaubnis oder nach 10 Sekunden
    func jetzt() async -> CLLocation? {
        fragen()
        if abgelehnt { return nil }
        if let l = letzter, l.timestamp.timeIntervalSinceNow > -10 { return l }
        manager.requestLocation()
        let ergebnis = await withCheckedContinuation { k in
            wartende.append(k)
            Task { @MainActor in
                try? await Task.sleep(for: .seconds(10))
                self.fertig(self.letzter)
            }
        }
        return ergebnis
    }

    private func fertig(_ l: CLLocation?) {
        let w = wartende
        wartende = []
        w.forEach { $0.resume(returning: l) }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let l = locations.last else { return }
        letzter = l
        fertig(l)
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        fertig(letzter)
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        erlaubt = manager.authorizationStatus
        if abgelehnt { fertig(nil) }
    }

    /// „Hauptstraße 12“ aus den Koordinaten, nil wenn nichts gefunden
    static func adresse(_ ort: Ort) async -> String? {
        let p = try? await CLGeocoder().reverseGeocodeLocation(CLLocation(latitude: ort.lat, longitude: ort.lon), preferredLocale: Locale(identifier: "de_DE")).first
        guard let p else { return nil }
        return [p.thoroughfare, p.subThoroughfare].compactMap { $0 }.joined(separator: " ").nilWennLeer ?? p.name
    }
}

extension CLLocation {
    var ort: Ort { Ort(lat: coordinate.latitude, lon: coordinate.longitude) }
}

extension Ort {
    var koordinate: CLLocationCoordinate2D { CLLocationCoordinate2D(latitude: lat, longitude: lon) }
}

extension String {
    var nilWennLeer: String? {
        let t = trimmingCharacters(in: .whitespacesAndNewlines)
        return t.isEmpty ? nil : t
    }
}
