import MapKit
import SwiftUI

struct BewertenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var name: String
    @State private var ort: Ort?
    @State private var typ: OrtTyp
    @State private var sterne = 0
    @State private var gruende: Set<Grund> = []
    @State private var fehler: String?
    @State private var speichert = false

    init(vorgabe: Entwurf) {
        _name = State(initialValue: vorgabe.name)
        _ort = State(initialValue: vorgabe.ort)
        _typ = State(initialValue: vorgabe.typ)
    }

    var body: some View {
        Form {
            Section {
                if let ort {
                    Map(initialPosition: .region(MKCoordinateRegion(center: ort.koordinate, latitudinalMeters: 250, longitudinalMeters: 250)), interactionModes: []) {
                        Marker("", coordinate: ort.koordinate).tint(.rot)
                    }
                    .aspectRatio(2.8, contentMode: .fit)
                    .listRowInsets(EdgeInsets())
                }
                // vorbelegt mit der Adresse, meistens will man aber „Ausgang S-Bahn“ oder so
                TextField("Wie heißt der Ort?", text: $name).font(.title3.bold())
            }
            Section("Für welche Aktion?") {
                Picker("Für welche Aktion?", selection: $typ) {
                    ForEach(OrtTyp.allCases, id: \.self) { Text($0.text).tag($0) }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
            }
            Section("Wie gut?") {
                HStack(spacing: 4) {
                    ForEach(1...5, id: \.self) { n in
                        Button { sterne = n } label: {
                            Image(systemName: n <= sterne ? "star.fill" : "star")
                                .font(.system(size: 30))
                                .foregroundStyle(n <= sterne ? Color.orange : Color.secondary)
                                .frame(width: 48, height: 48)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel("\(n) Sterne")
                    }
                }
                .accessibilityElement(children: .contain)
            }
            Section {
                ForEach(Grund.allCases, id: \.self) { g in
                    Button {
                        if gruende.contains(g) { gruende.remove(g) } else { gruende.insert(g) }
                    } label: {
                        HStack {
                            Text(g.text)
                            Spacer()
                            if gruende.contains(g) { Image(systemName: "checkmark").foregroundStyle(.rot) }
                        }
                    }
                    .tint(.primary)
                    .accessibilityAddTraits(gruende.contains(g) ? .isSelected : [])
                }
            } header: {
                Text("Warum? (mehrere möglich)")
            } footer: {
                Text("Die Bewertung zählt 24 Monate, danach verfällt sie.")
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
        }
        .navigationTitle("Standort bewerten")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Bewertung speichern", aktiv: sterne > 0 && !name.trimmingCharacters(in: .whitespaces).isEmpty, laedt: speichert) { speichern() }
        }
        .task {
            guard ort == nil, let l = await m.standort.jetzt() else { return }
            ort = l.ort
            if name.isEmpty { name = await Standort.adresse(l.ort) ?? "" }
        }
    }

    private func speichern() {
        guard let ort else {
            fehler = String(localized: "Kein Standort. Ist GPS an?")
            return
        }
        speichert = true
        Task {
            defer { speichert = false }
            do {
                try await m.orte.bewerten(Bewertung(gliederungId: m.gliederung, name: name.trimmingCharacters(in: .whitespaces), lat: ort.lat, lon: ort.lon, typ: typ, sterne: sterne, gruende: gruende))
                nav.zurueck()
            } catch {
                fehler = fehlerText(error, "Speichern ging nicht.")
            }
        }
    }
}
