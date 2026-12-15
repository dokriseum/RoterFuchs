import Foundation

/// Alle Zeiten in der App sind Berliner Zeit, auch wenn das Handy woanders eingestellt ist.
enum Zeit {
    static let berlin = TimeZone(identifier: "Europe/Berlin")!
    static let deutsch = Locale(identifier: "de_DE")

    static var kalender: Calendar {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = berlin
        c.locale = deutsch
        return c
    }

    private static func formatierer(_ muster: String) -> DateFormatter {
        let f = DateFormatter()
        f.locale = deutsch
        f.timeZone = berlin
        f.dateFormat = muster
        return f
    }

    /// „10“ bei voller Stunde, sonst „10:30“
    static func uhrzeit(_ d: Date) -> String {
        let t = kalender.dateComponents([.hour, .minute], from: d)
        if t.minute == 0 { return "\(t.hour ?? 0)" }
        return formatierer("H:mm").string(from: d)
    }

    /// immer mit Minuten, „9:05“
    static func uhrzeitGenau(_ d: Date) -> String { formatierer("H:mm").string(from: d) }

    /// „10–14 Uhr“ oder „10:30–12 Uhr“
    static func zeitraum(_ von: Date, _ bis: Date) -> String { "\(uhrzeit(von))–\(uhrzeit(bis)) Uhr" }

    /// „Sa, 19.12.“
    static func tagKurz(_ d: Date) -> String {
        let tag = formatierer("EE").string(from: d).replacingOccurrences(of: ".", with: "")
        return "\(tag), \(formatierer("d.M.").string(from: d))"
    }

    /// „Samstag, 19. Dezember“
    static func tagLang(_ d: Date) -> String { formatierer("EEEE, d. MMMM").string(from: d) }

    static func wochentag(_ d: Date) -> String { formatierer("EEEE").string(from: d) }

    static func datumKurz(_ d: Date) -> String { formatierer("d.M.").string(from: d) }

    /// „2026-12-20“ wie LocalDate vom Server, als Mittag in Berlin
    static func tag(_ text: String) -> Date? {
        let f = formatierer("yyyy-MM-dd")
        guard let d = f.date(from: text) else { return nil }
        return kalender.date(byAdding: .hour, value: 12, to: d)
    }

    static func tagText(_ d: Date) -> String { formatierer("yyyy-MM-dd").string(from: d) }

    /// „20.12.“ aus „2026-12-20“, zweistellig
    static func tagPunkt(_ text: String) -> String {
        guard let d = tag(text) else { return text }
        return formatierer("dd.MM.").string(from: d)
    }

    static func gleicherTag(_ a: Date, _ b: Date) -> Bool { kalender.isDate(a, inSameDayAs: b) }

    static func stunde(_ d: Date) -> Int { kalender.component(.hour, from: d) }

    static func tageZwischen(_ von: Date, _ bis: Date) -> Int {
        let k = kalender
        return k.dateComponents([.day], from: k.startOfDay(for: von), to: k.startOfDay(for: bis)).day ?? 0
    }
}
