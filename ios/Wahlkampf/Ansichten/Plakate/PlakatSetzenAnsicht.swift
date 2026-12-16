import MapKit
import SwiftUI

// über 20 m liegt man schnell auf der falschen Straßenseite
private let genauMeter = 20.0
private let motivFarben: [Color] = [Color(red: 0.35, green: 0.06, blue: 0.08), Color(red: 0.06, green: 0.15, blue: 0.31), Color(red: 0.29, green: 0.23, blue: 0.06)]

struct PlakatSetzenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var schritt = 1
    @State private var kamera: MapCameraPosition = .userLocation(fallback: .region(.lichtenberg))
    @State private var mitte: CLLocationCoordinate2D?
    @State private var adresse: String?
    @State private var motive: [Motiv] = []
    @State private var motiv: Motiv?
    @State private var format = Format.A1
    @State private var traeger = Traeger.LATERNE
    @State private var speichert = false
    @State private var fehler: String?

    var body: some View {
        Group {
            if schritt == 1 { position } else { angaben }
        }
        .navigationTitle("Plakat setzen")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(schritt == 2)
        .toolbar {
            if schritt == 2 {
                ToolbarItem(placement: .cancellationAction) {
                    Button { schritt = 1 } label: { Label("Zurück", systemImage: "chevron.backward") }
                }
            }
        }
        .task {
            motive = (try? await m.plakate.motive()) ?? []
            motiv = motiv ?? motive.first
        }
        .onAppear { m.standort.starten() }
        .onDisappear { m.standort.anhalten() }
    }

    // MARK: Schritt 1, Position

    private var position: some View {
        Map(position: $kamera) {
            UserAnnotation()
        }
        .mapControls { MapUserLocationButton() }
        .mapStyle(.standard(pointsOfInterest: .excludingAll))
        .onMapCameraChange(frequency: .onEnd) { k in
            mitte = k.region.center
            let o = Ort(lat: k.region.center.latitude, lon: k.region.center.longitude)
            // die Adresse folgt der Nadel, nicht nur dem GPS
            Task { adresse = await Standort.adresse(o) }
        }
        .overlay {
            // Nadel bleibt in der Mitte, verschoben wird die Karte darunter
            Nadel()
            Text("Karte verschieben")
                .font(.caption.weight(.medium))
                .padding(.horizontal, 10)
                .padding(.vertical, 4)
                .background(.regularMaterial, in: Capsule())
                .offset(y: 22)
                .allowsHitTesting(false)
        }
        .overlay(alignment: .topLeading) { genauigkeit.padding(12) }
        .safeAreaInset(edge: .bottom) {
            VStack(alignment: .leading, spacing: 14) {
                Text(adresse ?? String(localized: "Position wird gesucht …")).font(.headline)
                HauptKnopf("Position passt", aktiv: mitte != nil) { schritt = 2 }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.bar)
        }
    }

    @ViewBuilder
    private var genauigkeit: some View {
        if let l = m.standort.letzter, l.horizontalAccuracy >= 0 {
            let g = Int(l.horizontalAccuracy.rounded())
            let genau = l.horizontalAccuracy <= genauMeter
            Label(genau ? "GPS ± \(g) m" : "GPS ungenau (± \(g) m), Nadel prüfen", systemImage: genau ? "checkmark.circle" : "exclamationmark.triangle")
                .font(.caption.weight(.medium))
                .labelStyle(GenauStil(farbe: genau ? .green : .orange))
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 8))
                .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(genau ? Color.clear : Color.orange.opacity(0.6), lineWidth: 1))
        } else if m.standort.abgelehnt {
            Label("Ohne Standortfreigabe die Karte an die richtige Stelle schieben.", systemImage: "location.slash")
                .font(.caption)
                .padding(8)
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 8))
        }
    }

    // MARK: Schritt 2, Angaben

    private var angaben: some View {
        Form {
            if !motive.isEmpty {
                Section("Motiv") {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) {
                            ForEach(Array(motive.enumerated()), id: \.element.id) { i, mo in
                                motivKarte(mo, i)
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
            }
            Section("Format") {
                Picker("Format", selection: $format) {
                    ForEach(Format.allCases, id: \.self) { f in
                        // im Segment ist kein Platz für „Dreieckständer“
                        Text(f == .DREIECKSTAENDER ? "Dreieck" : f.text)
                            .accessibilityLabel(f.text)
                            .tag(f)
                    }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
            }
            Section {
                Picker("Befestigt an", selection: $traeger) {
                    ForEach(Traeger.allCases, id: \.self) { Text($0.text).tag($0) }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
            } header: {
                Text("Befestigt an")
            } footer: {
                Text("Funktioniert auch ohne Netz. Wir übertragen, sobald du wieder online bist.")
            }
            if let fehler {
                Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
            }
        }
        .untenKnopf {
            HauptKnopf("Plakat speichern", laedt: speichert) { speichern() }
        }
    }

    private func motivKarte(_ mo: Motiv, _ i: Int) -> some View {
        let an = mo.id == motiv?.id
        return Button { motiv = mo } label: {
            VStack(alignment: .leading, spacing: 6) {
                // Platzhalter bis es echte Vorschaubilder vom Server gibt
                RoundedRectangle(cornerRadius: 8).fill(motivFarben[i % motivFarben.count]).aspectRatio(0.8, contentMode: .fit)
                Text(mo.name).font(.caption.weight(.semibold)).lineLimit(1)
                if let b = mo.beschreibung { Text(b).font(.caption2).foregroundStyle(.secondary).lineLimit(2) }
            }
            .frame(width: 104)
            .padding(8)
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(an ? Color.rot : Color(.separator), lineWidth: an ? 2 : 1))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(an ? .isSelected : [])
    }

    private func speichern() {
        guard let c = mitte else { return }
        speichert = true
        fehler = nil
        let neu = NeuesPlakat(gliederungId: m.gliederung, motivId: motiv?.id, format: format, traeger: traeger, lat: c.latitude, lon: c.longitude)
        Task {
            defer { speichert = false }
            do {
                // offline gibt es das Plakat auf dem Server noch nicht, also zurück zur Karte
                if try await m.plakate.setzen(neu) { nav.ersetzen(.plakat(neu.id, neu: true)) } else { nav.zurueck() }
            } catch {
                fehler = fehlerText(error, "Speichern ging nicht.")
            }
        }
    }
}

private struct GenauStil: LabelStyle {
    let farbe: Color

    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 6) {
            configuration.icon.foregroundStyle(farbe)
            configuration.title
        }
    }
}
