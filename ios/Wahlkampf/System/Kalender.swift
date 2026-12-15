import EventKit
import EventKitUI
import SwiftUI

/// Termin in den Kalender, über den Dialog des Systems. Ohne Leserechte, nur Schreiben (iOS 17+).
struct KalenderDialog: UIViewControllerRepresentable {
    let aktion: Aktion
    let fertig: () -> Void

    func makeCoordinator() -> Koordinator { Koordinator(fertig) }

    func makeUIViewController(context: Context) -> EKEventEditViewController {
        let speicher = EKEventStore()
        let e = EKEvent(eventStore: speicher)
        e.title = aktion.titel
        e.startDate = aktion.beginn
        e.endDate = aktion.ende
        e.location = aktion.treffpunkt ?? aktion.ortText
        e.timeZone = Zeit.berlin
        e.notes = aktion.material.map { "Material: \($0)" }
        let v = EKEventEditViewController()
        v.eventStore = speicher
        v.event = e
        v.editViewDelegate = context.coordinator
        return v
    }

    func updateUIViewController(_ uiViewController: EKEventEditViewController, context: Context) {}

    final class Koordinator: NSObject, EKEventEditViewDelegate {
        let fertig: () -> Void
        init(_ fertig: @escaping () -> Void) { self.fertig = fertig }

        func eventEditViewController(_ controller: EKEventEditViewController, didCompleteWith action: EKEventEditViewAction) {
            fertig()
        }
    }
}
