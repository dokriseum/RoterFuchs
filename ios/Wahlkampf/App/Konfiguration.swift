import Foundation

/// Adressen aus der Info.plist, gesetzt über die Build-Einstellungen in project.yml
enum Konfiguration {
    static var api: URL { url("API_URL", "https://api.wahlkampf.invalid") }
    static var issuer: URL { url("ISSUER", "https://login.wahlkampf.invalid/realms/wahlkampf") }

    private static func url(_ schluessel: String, _ vorgabe: String) -> URL {
        let text = Bundle.main.object(forInfoDictionaryKey: schluessel) as? String
        return URL(string: text?.nilWennLeer ?? vorgabe) ?? URL(string: vorgabe)!
    }
}
