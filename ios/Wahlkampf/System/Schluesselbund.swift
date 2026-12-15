import Foundation
import Security

/// Tokens und Gliederung im Schlüsselbund, nur auf diesem Gerät und nicht im Backup (SEC-04)
struct Schluesselbund: Tresor {
    let dienst: String

    init(dienst: String = Bundle.main.bundleIdentifier ?? "de.roterfuchs.wahlkampf") {
        self.dienst = dienst
    }

    private func abfrage(_ name: String) -> [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: dienst,
            kSecAttrAccount as String: name,
        ]
    }

    func lesen(_ name: String) -> Data? {
        var q = abfrage(name)
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var ergebnis: CFTypeRef?
        guard SecItemCopyMatching(q as CFDictionary, &ergebnis) == errSecSuccess else { return nil }
        return ergebnis as? Data
    }

    func schreiben(_ name: String, _ daten: Data?) {
        SecItemDelete(abfrage(name) as CFDictionary)
        guard let daten else { return }
        var q = abfrage(name)
        q[kSecValueData as String] = daten
        // nach dem ersten Entsperren, damit der Abgleich im Hintergrund ein Token bekommt
        q[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(q as CFDictionary, nil)
    }
}
