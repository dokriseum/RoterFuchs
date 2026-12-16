import SwiftUI
import UserNotifications

struct AngemeldetAnsicht: View {
    let aktionId: String
    let schichtId: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var aktion: Aktion?
    @State private var erinnern = true
    @State private var kalender = false
    @State private var fehler: String?

    private var schicht: Schicht? { aktion?.schichten.first { $0.id == schichtId } }

    var body: some View {
        Laden(wert: aktion.flatMap { a in schicht.map { (a, $0) } }, fehler: nil) { a, s in
            List {
                Section {
                    VStack(alignment: .leading, spacing: 12) {
                        Image(systemName: "checkmark")
                            .font(.system(size: 30, weight: .semibold))
                            .foregroundStyle(.green)
                            .frame(width: 64, height: 64)
                            .overlay(Circle().strokeBorder(.green.opacity(0.5), lineWidth: 1))
                        Text("Du bist dabei: \(Zeit.tagKurz(s.beginn)), \(Zeit.zeitraum(s.beginn, s.ende))")
                            .font(.title2.bold())
                        Text([a.titel, a.treffpunkt].compactMap { $0 }.joined(separator: ", ") + ". Die Ansprechperson sieht deine Zusage. Abmelden geht hier mit einem Tipp.")
                            .foregroundStyle(.secondary)
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                }
                Section {
                    Toggle(isOn: $erinnern) {
                        VStack(alignment: .leading) {
                            Text("Erinnerung am Vortag")
                            Text("18 Uhr").font(.subheadline).foregroundStyle(.secondary)
                        }
                    }
                }
                Section {
                    Button { kalender = true } label: { Label("In meinen Kalender", systemImage: "calendar.badge.plus") }
                    Button("Wieder abmelden", role: .destructive) { abmelden(a, s) }
                }
                if let fehler {
                    Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
            }
            .onChange(of: erinnern, initial: true) { _, an in
                if an { Erinnerung.planen(a, s) } else { Erinnerung.weg(a.id, s.id) }
            }
            .sheet(isPresented: $kalender) { KalenderDialog(aktion: a) { kalender = false }.ignoresSafeArea() }
        }
        .navigationTitle("Angemeldet")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Fertig") { nav.zurueck(); nav.zurueck() }
        }
        .task { aktion = try? await m.aktionen.eine(aktionId) }
    }

    private func abmelden(_ a: Aktion, _ s: Schicht) {
        Task {
            do {
                _ = try await m.aktionen.abmelden(a.id, s.id)
                Erinnerung.weg(a.id, s.id)
                nav.zurueck()
            } catch {
                // klappt das Abmelden nicht, bleibt die Schicht offen stehen
                fehler = fehlerText(error, "Abmelden ging nicht.")
            }
        }
    }
}

/// lokale Mitteilung am Vortag um 18 Uhr Berliner Zeit
enum Erinnerung {
    static func kennung(_ aktion: String, _ schicht: String) -> String { "erinnerung-\(aktion)-\(schicht)" }

    static func planen(_ a: Aktion, _ s: Schicht) {
        let k = Zeit.kalender
        guard let vortag = k.date(byAdding: .day, value: -1, to: s.beginn),
              let um18 = k.date(bySettingHour: 18, minute: 0, second: 0, of: vortag),
              um18 > .now else { return }
        let inhalt = UNMutableNotificationContent()
        inhalt.title = a.titel
        inhalt.body = String(localized: "Morgen \(Zeit.zeitraum(s.beginn, s.ende))") + (a.treffpunkt.map { ", \($0)" } ?? "")
        inhalt.userInfo = ["aktion": a.id]
        var teile = k.dateComponents([.year, .month, .day, .hour, .minute], from: um18)
        teile.timeZone = Zeit.berlin
        let anfrage = UNNotificationRequest(identifier: kennung(a.id, s.id), content: inhalt, trigger: UNCalendarNotificationTrigger(dateMatching: teile, repeats: false))
        UNUserNotificationCenter.current().add(anfrage)
    }

    static func weg(_ aktion: String, _ schicht: String) {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [kennung(aktion, schicht)])
    }
}
