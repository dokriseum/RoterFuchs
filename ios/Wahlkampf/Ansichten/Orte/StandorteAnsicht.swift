import MapKit
import SwiftUI

struct StandorteAnsicht: View {
    @Environment(AppModell.self) private var m
    @State private var typ = OrtTyp.INFOSTAND
    @State private var zeit: Tageszeit?
    @State private var orte: [GuterOrt]?
    @State private var warnung: Warnung?

    var body: some View {
        List {
            Section {
                Kapseln(werte: OrtTyp.allCases, text: \.text, gewaehlt: { $0 == typ }, waehlen: { typ = $0 })
                Kapseln(werte: [nil] + Tageszeit.allCases.map(Optional.some), text: { $0?.text ?? "Ganzer Tag" }, gewaehlt: { $0 == zeit }, waehlen: { zeit = $0 })
            }
            .listRowInsets(EdgeInsets(top: 2, leading: 0, bottom: 2, trailing: 0))
            .listRowBackground(Color.clear)
            Section {
                // Wärmekarte: je besser bewertet, desto kräftiger der Kreis
                Map(initialPosition: .region(.lichtenberg)) {
                    ForEach(Array((orte ?? []).enumerated()), id: \.offset) { _, o in
                        MapCircle(center: CLLocationCoordinate2D(latitude: o.lat, longitude: o.lon), radius: 60 + o.schnitt * 25)
                            .foregroundStyle(Color.rot.opacity(0.12 + 0.12 * o.schnitt / 5 * 3))
                    }
                    UserAnnotation()
                }
                .mapControls { MapUserLocationButton() }
                .aspectRatio(1.6, contentMode: .fit)
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            }
            if let orte {
                if orte.isEmpty {
                    Hinweis(text: "Für diese Auswahl gibt es noch keine Bewertung. Warst du schon an einem Ort? Dann bewerte ihn unten.")
                        .listRowInsets(EdgeInsets())
                        .listRowBackground(Color.clear)
                } else {
                    Section {
                        ForEach(Array(orte.prefix(10).enumerated()), id: \.offset) { _, o in
                            NavigationLink(value: Ziel.bewerten(Entwurf(name: o.name, ort: Ort(lat: o.lat, lon: o.lon), typ: typ))) {
                                Zeile(titel: o.name, untertitel: [o.schnitt.formatted(.number.precision(.fractionLength(1)).locale(Zeit.deutsch)), o.anzahl == 1 ? "1 Bewertung" : "\(o.anzahl) Bewertungen", o.gruende.first?.text].compactMap { $0 }.joined(separator: " · "), symbol: "star", farbe: .orange)
                            }
                        }
                    }
                }
            }
            if let w = warnung {
                Hinweis(text: "Nur für Koordination\n\(w.text)", art: .warnung)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .navigationTitle("Gute Standorte")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            NavigationLink(value: Ziel.bewerten(Entwurf(typ: typ))) { Text("Diesen Ort bewerten").frame(maxWidth: .infinity) }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .tint(.primary)
        }
        .task(id: "\(typ.rawValue)-\(zeit?.rawValue ?? "")") {
            orte = (try? await m.orte.beste(m.gliederung, typ, zeit)) ?? []
        }
        .task { warnung = await m.orte.warnungen(m.gliederung) }
    }
}
