import Foundation

/// App für den Store: keine Demo. Der Code aus ios/Demo ist in diesem Ziel gar nicht erst drin.
enum Umgebung {
    @MainActor
    static func demo(_ sitzung: Sitzung) -> Demo? { nil }
}
