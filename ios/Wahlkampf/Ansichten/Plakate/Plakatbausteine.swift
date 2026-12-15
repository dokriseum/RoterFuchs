import MapKit
import SwiftUI

extension PlakatStatus {
    var farbe: Color {
        switch self {
        case .HAENGT: .green
        case .BESCHAEDIGT: .orange
        case .ENTWENDET: .rot
        case .ABGEHAENGT: .blue
        }
    }

    /// Form zusätzlich zur Farbe, damit es auch ohne Farbsehen lesbar ist
    var symbol: String {
        switch self {
        case .HAENGT: "checkmark"
        case .BESCHAEDIGT: "exclamationmark"
        case .ENTWENDET: "xmark"
        case .ABGEHAENGT: "arrow.down"
        }
    }
}

/// Punkt auf der Karte für ein Plakat
struct PlakatPunkt: View {
    let status: PlakatStatus

    var body: some View {
        Image(systemName: status.symbol)
            .font(.system(size: 9, weight: .heavy))
            .foregroundStyle(.white)
            .frame(width: 20, height: 20)
            .background(status.farbe, in: Circle())
            .overlay(Circle().strokeBorder(.white, lineWidth: 1.5))
            .shadow(color: .black.opacity(0.2), radius: 1, y: 1)
    }
}

/// Teilen-Blatt des Systems für eine Datei, z. B. den CSV-Export
struct TeilenBlatt: UIViewControllerRepresentable {
    let datei: URL

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [datei], applicationActivities: nil)
    }

    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}

/// legt Daten als Datei im temporären Ordner ab, zum Teilen
func exportDatei(_ daten: Data, _ name: String) throws -> URL {
    let ordner = FileManager.default.temporaryDirectory.appendingPathComponent("export", isDirectory: true)
    try FileManager.default.createDirectory(at: ordner, withIntermediateDirectories: true)
    let url = ordner.appendingPathComponent(name)
    try daten.write(to: url, options: [.atomic, .completeFileProtection])
    return url
}

extension URL: @retroactive Identifiable {
    public var id: String { absoluteString }
}

func kmText(_ m: Int) -> String {
    m < 1000 ? "\(m) m" : (Double(m) / 1000).formatted(.number.precision(.fractionLength(1)).locale(Zeit.deutsch)) + " km"
}
