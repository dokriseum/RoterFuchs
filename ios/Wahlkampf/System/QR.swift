import CoreImage
import CoreImage.CIFilterBuiltins
import SwiftUI

/// QR-Code als Bild, scharf skaliert. Fehlerkorrektur M wie in der Android-App.
enum QR {
    static func bild(_ text: String) -> Image? {
        let f = CIFilter.qrCodeGenerator()
        f.message = Data(text.utf8)
        f.correctionLevel = "M"
        guard let ci = f.outputImage?.transformed(by: CGAffineTransform(scaleX: 12, y: 12)),
              let cg = CIContext().createCGImage(ci, from: ci.extent) else { return nil }
        return Image(decorative: cg, scale: 1).interpolation(.none)
    }
}

struct QRBild: View {
    let text: String

    var body: some View {
        Group {
            if let b = QR.bild(text) {
                b.resizable().scaledToFit()
            } else {
                Image(systemName: "qrcode").resizable().scaledToFit().foregroundStyle(.secondary)
            }
        }
        .padding(12)
        // QR-Codes brauchen hellen Grund, auch im dunklen Modus
        .background(.white, in: RoundedRectangle(cornerRadius: 12))
        .accessibilityLabel("QR-Code")
    }
}
