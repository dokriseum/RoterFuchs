import Foundation

enum Feld: String, Codable, CaseIterable, Hashable, Sendable, CodingKeyRepresentable {
    case FUNKTION, GLIEDERUNG, EMAIL, TELEFON, SIGNAL, THEMEN

    var text: String {
        switch self {
        case .FUNKTION: "Funktion"
        case .GLIEDERUNG: "Gliederung"
        case .EMAIL: "E-Mail"
        case .TELEFON: "Telefon"
        case .SIGNAL: "Signal"
        case .THEMEN: "Themen"
        }
    }
}

/// NET-01. Der Name ist immer drauf, alles andere nur wenn freigegeben.
struct Visitenkarte: Codable, Hashable, Sendable {
    var name: String
    var werte: [Feld: String] = [:]
    var frei: Set<Feld> = [.FUNKTION, .GLIEDERUNG, .EMAIL, .THEMEN]

    func sichtbar(_ f: Feld) -> String? {
        guard frei.contains(f), let w = werte[f], !w.trimmingCharacters(in: .whitespaces).isEmpty else { return nil }
        return w
    }
}

/// vCard 4.0 nach RFC 6350, damit auch Kamera-Apps ohne unsere App etwas damit anfangen können (NET-02)
func vcard(_ k: Visitenkarte) -> String {
    func esc(_ s: String) -> String {
        s.replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: ",", with: "\\,")
            .replacingOccurrences(of: ";", with: "\\;")
            .replacingOccurrences(of: "\n", with: "\\n")
    }
    func nummer(_ s: String) -> String { s.filter { $0.isNumber || $0 == "+" } }

    var z = ["BEGIN:VCARD", "VERSION:4.0", "FN:\(esc(k.name))"]
    let teile = k.name.trimmingCharacters(in: .whitespaces).split(separator: " ").map(String.init)
    z.append("N:\(esc(teile.last ?? ""));\(esc(teile.dropLast().joined(separator: " ")));;;")
    if let w = k.sichtbar(.GLIEDERUNG) { z.append("ORG:\(esc(w))") }
    if let w = k.sichtbar(.FUNKTION) { z.append("TITLE:\(esc(w))") }
    if let w = k.sichtbar(.EMAIL) { z.append("EMAIL:\(esc(w))") }
    if let w = k.sichtbar(.TELEFON) { z.append("TEL;VALUE=uri;TYPE=cell:tel:\(nummer(w))") }
    if let w = k.sichtbar(.SIGNAL) { z.append("IMPP:sgnl://signal.me/#p/\(nummer(w))") }
    if let w = k.sichtbar(.THEMEN) { z.append("NOTE:\(esc("Themen: \(w)"))") }
    z.append("END:VCARD")
    return z.joined(separator: "\r\n") + "\r\n"
}

enum Darstellung: String, Codable, CaseIterable, Hashable, Sendable {
    case SYSTEM, HELL, DUNKEL

    var text: String {
        switch self {
        case .SYSTEM: "System"
        case .HELL: "Hell"
        case .DUNKEL: "Dunkel"
        }
    }
}
