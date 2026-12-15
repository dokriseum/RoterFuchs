import Foundation

/// Fehlt ein Feld im JSON, nimmt der Decoder diesen Wert. So wie die Vorgaben
/// in den Kotlin-Klassen der Android-App.
protocol Vorgabe {
    associatedtype Wert: Codable & Hashable & Sendable
    static var wert: Wert { get }
}

@propertyWrapper
struct Standard<V: Vorgabe>: Codable, Hashable, Sendable {
    var wrappedValue: V.Wert

    init(wrappedValue: V.Wert) {
        self.wrappedValue = wrappedValue
    }

    init(from decoder: Decoder) throws {
        wrappedValue = try decoder.singleValueContainer().decode(V.Wert.self)
    }

    func encode(to encoder: Encoder) throws {
        var c = encoder.singleValueContainer()
        try c.encode(wrappedValue)
    }
}

extension KeyedDecodingContainer {
    func decode<V>(_ typ: Standard<V>.Type, forKey key: Key) throws -> Standard<V> {
        try decodeIfPresent(typ, forKey: key) ?? Standard(wrappedValue: V.wert)
    }
}

enum Null: Vorgabe { static var wert: Int { 0 } }
enum Eins: Vorgabe { static var wert: Int { 1 } }
enum Falsch: Vorgabe { static var wert: Bool { false } }
enum Leer<E: Codable & Hashable & Sendable>: Vorgabe { static var wert: [E] { [] } }
enum LeereMenge<E: Codable & Hashable & Sendable>: Vorgabe { static var wert: Set<E> { [] } }
enum LeereZuordnung: Vorgabe { static var wert: [String: String] { [:] } }
