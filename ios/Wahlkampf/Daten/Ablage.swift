import Foundation

/// Dateien der App auf dem Gerät. Unter iOS mit Datenschutzklasse und ohne
/// iCloud-Backup, so wie die Android-App nichts in die Cloud-Sicherung gibt.
struct Ablage: Sendable {
    enum Schutz: Sendable {
        /// lesbar, sobald das Gerät nach dem Start einmal entsperrt war. Für den Abgleich im Hintergrund.
        case nachEntsperren
        /// nur lesbar, solange das Gerät entsperrt ist
        case voll
    }

    let ordner: URL

    init(ordner: URL) {
        self.ordner = ordner
        try? FileManager.default.createDirectory(at: ordner, withIntermediateDirectories: true)
        var u = ordner
        var werte = URLResourceValues()
        werte.isExcludedFromBackup = true
        try? u.setResourceValues(werte)
    }

    /// Application Support der App, Unterordner „Wahlkampf“
    static var standard: Ablage {
        let basis = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        return Ablage(ordner: basis.appendingPathComponent("Wahlkampf", isDirectory: true))
    }

    func lesen<T: Decodable>(_ typ: T.Type, _ name: String) -> T? {
        guard let d = try? Data(contentsOf: datei(name)) else { return nil }
        return try? Json.lesen(typ, d)
    }

    func schreiben<T: Encodable>(_ wert: T, _ name: String, schutz: Schutz = .nachEntsperren) {
        guard let d = try? Json.schreiben(wert) else { return }
        #if canImport(Darwin)
        let optionen: Data.WritingOptions = schutz == .voll
            ? [.atomic, .completeFileProtection]
            : [.atomic, .completeFileProtectionUntilFirstUserAuthentication]
        #else
        let optionen: Data.WritingOptions = [.atomic]
        #endif
        try? d.write(to: datei(name), options: optionen)
    }

    func loeschen(_ name: String) {
        try? FileManager.default.removeItem(at: datei(name))
    }

    /// beim Abmelden und Konto löschen
    func alles() {
        try? FileManager.default.removeItem(at: ordner)
        try? FileManager.default.createDirectory(at: ordner, withIntermediateDirectories: true)
    }

    private func datei(_ name: String) -> URL {
        // Namen kommen aus dem Code, Gliederungs-IDs sind UUIDs. Trotzdem nichts außer Buchstaben, Ziffern und -
        let sauber = String(name.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) || $0 == "-" })
        return ordner.appendingPathComponent(sauber + ".json")
    }
}
