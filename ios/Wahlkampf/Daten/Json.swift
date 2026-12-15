import Foundation

/// Zeitpunkte kommen als ISO 8601, mit oder ohne Sekundenbruchteile (Instant.toString in Kotlin).
enum Json {
    static func zeit(_ text: String) -> Date? {
        if let d = try? Date(text, strategy: Date.ISO8601FormatStyle(includingFractionalSeconds: true)) { return d }
        return try? Date(text, strategy: Date.ISO8601FormatStyle())
    }

    static func text(_ d: Date) -> String {
        d.formatted(Date.ISO8601FormatStyle(includingFractionalSeconds: true))
    }

    static var decoder: JSONDecoder {
        let d = JSONDecoder()
        d.dateDecodingStrategy = .custom { dec in
            let c = try dec.singleValueContainer()
            let s = try c.decode(String.self)
            guard let z = zeit(s) else {
                throw DecodingError.dataCorruptedError(in: c, debugDescription: "kein Zeitpunkt: \(s)")
            }
            return z
        }
        return d
    }

    static var encoder: JSONEncoder {
        let e = JSONEncoder()
        e.dateEncodingStrategy = .custom { d, enc in
            var c = enc.singleValueContainer()
            try c.encode(text(d))
        }
        e.outputFormatting = [.sortedKeys, .withoutEscapingSlashes]
        return e
    }

    static func lesen<T: Decodable>(_ typ: T.Type, _ daten: Data) throws -> T {
        try decoder.decode(typ, from: daten)
    }

    static func schreiben<T: Encodable>(_ wert: T) throws -> Data {
        try encoder.encode(wert)
    }

    static func textVon<T: Encodable>(_ wert: T) -> String {
        (try? schreiben(wert)).flatMap { String(data: $0, encoding: .utf8) } ?? "{}"
    }
}
