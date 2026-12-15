import BackgroundTasks
import Foundation
import UserNotifications

/// Holt im Hintergrund neue Nachrichten und zeigt sie als Mitteilung, wie der WorkManager unter Android.
/// iOS entscheidet selbst, wann das läuft. Für Spontanaktionen in der Nähe reicht das, Push gibt es nicht.
enum Hintergrund {
    static let aufgabe = "de.roterfuchs.wahlkampf.nachrichten"

    static func planen() {
        let a = BGAppRefreshTaskRequest(identifier: aufgabe)
        a.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
        try? BGTaskScheduler.shared.submit(a)
    }

    static func erlaubnisFragen() async {
        _ = try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])
    }

    @MainActor
    static func lauf(_ m: AppModell) async {
        guard m.sitzung.angemeldet else { return }
        await abholen(m.nachrichten)
        _ = await m.abgleich.anstossen().value
    }

    @MainActor
    static func abholen(_ nachrichten: NachrichtenRepository) async {
        planen()
        guard let neu = try? await nachrichten.neue() else { return }
        for n in neu {
            let inhalt = UNMutableNotificationContent()
            inhalt.title = n.titel
            inhalt.body = n.text
            inhalt.sound = .default
            if let a = n.aktionId { inhalt.userInfo = ["aktion": a] }
            try? await UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: n.id, content: inhalt, trigger: nil))
            try? await nachrichten.gelesen(n.id)
        }
    }
}
