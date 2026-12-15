import MapKit
import SwiftUI
import UserNotifications

struct AbhaengenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @Environment(\.openURL) private var oeffnen
    @State private var r: AbhaengRoute?
    @State private var fehler: String?
    @AppStorage("abhaengErinnerung") private var erinnern = false

    var body: some View {
        Laden(wert: r, fehler: fehler, nochmal: { Task { await laden() } }) { r in
            List {
                Hinweis(text: fristText(r), art: .warnung, symbol: "clock")
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                Section {
                    let anteil = r.gesamt == 0 ? 0 : Double(r.abgehaengt) / Double(r.gesamt)
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text("\(r.abgehaengt) von \(r.gesamt) abgehängt").font(.headline)
                            Spacer()
                            Text(anteil.formatted(.percent.precision(.fractionLength(0)).locale(Zeit.deutsch))).font(.headline)
                        }
                        ProgressView(value: anteil).tint(.green)
                    }
                    .padding(.vertical, 4)
                }
                Section("Kürzeste Route für heute · \(r.route.count) Plakate · \(kmText(r.laengeMeter))") {
                    Map(initialPosition: r.route.isEmpty ? .region(.lichtenberg) : .automatic) {
                        if r.route.count > 1 {
                            MapPolyline(coordinates: r.route.map { CLLocationCoordinate2D(latitude: $0.lat, longitude: $0.lon) }).stroke(.blue.opacity(0.6), lineWidth: 3)
                        }
                        ForEach(r.route) { p in
                            Annotation("", coordinate: CLLocationCoordinate2D(latitude: p.lat, longitude: p.lon), anchor: .center) { PlakatPunkt(status: p.status) }
                        }
                        UserAnnotation()
                    }
                    .frame(height: 200)
                    .listRowInsets(EdgeInsets())
                    if let p = r.route.first {
                        NavigationLink(value: Ziel.plakat(p.id)) {
                            Zeile(titel: "Nächstes: Plakat #\(p.nummer)", untertitel: "\(p.traeger.text) · \(r.ersterAbstandMeter.map(kmText) ?? String(localized: "Abstand unbekannt")) entfernt", symbol: "doc.richtext")
                        }
                    }
                    Toggle(isOn: $erinnern) {
                        VStack(alignment: .leading) {
                            Text("Erinnerung täglich 18 Uhr")
                            Text("bis alle abgehängt sind").font(.subheadline).foregroundStyle(.secondary)
                        }
                    }
                }
            }
            .untenKnopf {
                HauptKnopf("Route starten", aktiv: !r.route.isEmpty) { r.route.first.map(starten) }
            }
        }
        .navigationTitle("Abhängen")
        .navigationBarTitleDisplayMode(.inline)
        .onChange(of: erinnern) { _, an in an ? ErinnerungAbhaengen.planen() : ErinnerungAbhaengen.weg() }
        .task { await laden() }
    }

    private func fristText(_ r: AbhaengRoute) -> String {
        guard let wahl = Zeit.tag(r.wahltag), let frist = Zeit.tag(r.frist) else { return "" }
        let heute = Date.now
        let rest = Zeit.tageZwischen(heute, frist)
        let anfang: String
        if Zeit.gleicherTag(heute, wahl) { anfang = "Heute ist Wahl. " } else if heute > wahl { anfang = "Wahl war am \(Zeit.tagPunkt(r.wahltag)) " } else { anfang = "Wahl ist am \(Zeit.tagPunkt(r.wahltag)) " }
        let ende: String = switch rest {
        case 2...: "Noch \(rest) Tage."
        case 1: "Noch 1 Tag."
        case 0: "Heute ist der letzte Tag."
        default: "Frist ist vorbei!"
        }
        return anfang + "Euer Bezirk verlangt das Abhängen bis \(Zeit.tagPunkt(r.frist)) " + ende
    }

    /// Fußweg in Apple Karten
    private func starten(_ p: Plakat) {
        if let u = URL(string: "https://maps.apple.com/?daddr=\(p.lat),\(p.lon)&dirflg=w") { oeffnen(u) }
    }

    private func laden() async {
        // ohne Standort ab Rathaus Lichtenberg, besser als gar nichts
        let ort = await m.standort.jetzt()?.ort ?? Ort(lat: 52.5157, lon: 13.4799)
        do {
            r = try await m.plakate.abhaengen(m.gliederung, ort)
            fehler = nil
        } catch {
            fehler = fehlerText(error, "Route konnte nicht geladen werden.")
        }
    }
}

enum ErinnerungAbhaengen {
    static let kennung = "abhaengen-taeglich"

    static func planen() {
        let inhalt = UNMutableNotificationContent()
        inhalt.title = String(localized: "Plakate abhängen")
        inhalt.body = String(localized: "Schau nach, welche noch hängen.")
        var t = DateComponents()
        t.hour = 18
        t.timeZone = Zeit.berlin
        UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: kennung, content: inhalt, trigger: UNCalendarNotificationTrigger(dateMatching: t, repeats: true)))
    }

    static func weg() {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [kennung])
    }
}
