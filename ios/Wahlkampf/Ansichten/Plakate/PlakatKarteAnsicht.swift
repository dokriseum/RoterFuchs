import MapKit
import SwiftUI

struct PlakatKarteAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var plakate: [Plakat] = []
    @State private var motive: [Motiv] = []
    @State private var motiv: Motiv?
    @State private var status: PlakatStatus?
    @State private var nurAlte = false
    @State private var fehler: String?
    @State private var keinZugriff = false
    @State private var kontingent: Kontingent?
    @State private var kamera: MapCameraPosition = .userLocation(fallback: .region(.lichtenberg))
    @State private var geladen = Date.now

    private var sichtbar: [Plakat] {
        let grenze = geladen.addingTimeInterval(-14 * 24 * 3600)
        return plakate.filter { p in
            (motiv == nil || p.motivId == motiv?.id) && (status == nil || p.status == status) && (!nurAlte || p.gesetztAm < grenze)
        }
    }

    private func anzahl(_ s: PlakatStatus) -> Int { plakate.filter { $0.status == s }.count }

    var body: some View {
        Map(position: $kamera) {
            ForEach(sichtbar) { p in
                Annotation("#\(p.nummer)", coordinate: CLLocationCoordinate2D(latitude: p.lat, longitude: p.lon), anchor: .center) {
                    Button { nav.zeige(.plakat(p.id)) } label: { PlakatPunkt(status: p.status) }
                        .accessibilityLabel("Plakat \(p.nummer), \(p.status.text)")
                }
                .annotationTitles(.hidden)
            }
            UserAnnotation()
        }
        .mapControls {
            MapUserLocationButton()
            MapCompass()
            MapScaleView()
        }
        .mapStyle(.standard(pointsOfInterest: .excludingAll))
        .safeAreaInset(edge: .top) { oben }
        .safeAreaInset(edge: .bottom) { unten }
        .toolbar(.hidden, for: .navigationBar)
        .task(id: m.gliederung) { await laden() }
        .onAppear { m.standort.fragen() }
    }

    private var oben: some View {
        VStack(alignment: .leading, spacing: 10) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    Menu {
                        Button("Alle Motive") { motiv = nil }
                        ForEach(motive) { mo in Button(mo.name) { motiv = mo } }
                    } label: { filterKapsel(motiv?.name ?? String(localized: "Motiv"), an: motiv != nil, menue: true) }
                    Menu {
                        Button("Jeder Status") { status = nil }
                        ForEach(PlakatStatus.allCases, id: \.self) { s in Button(s.text) { status = s } }
                    } label: { filterKapsel(status?.text ?? String(localized: "Status"), an: status != nil, menue: true) }
                    Button { nurAlte.toggle() } label: { filterKapsel(String(localized: "Älter als 14 Tage"), an: nurAlte, menue: false) }
                        .accessibilityAddTraits(nurAlte ? .isSelected : [])
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 2)
            }
            Group {
                if let k = kontingent, Double(k.genutzt) >= Double(k.genehmigt) * 0.9 {
                    Hinweis(text: "\(k.gliederung): \(k.genutzt) von \(k.genehmigt) genehmigten Plakaten hängen", art: .warnung)
                }
                if let fehler {
                    Hinweis(text: fehler, art: .warnung, knopf: "Nochmal versuchen") { Task { await laden() } }
                }
                if keinZugriff {
                    Hinweis(text: "Deine Rolle hat keinen Plakatdienst. Frag die Wahlkampfleitung, wenn du mithängen willst.")
                }
            }
            .padding(.horizontal, 16)
            .shadow(color: .black.opacity(0.12), radius: 8, y: 2)
        }
        .padding(.top, 4)
    }

    private func filterKapsel(_ text: String, an: Bool, menue: Bool) -> some View {
        HStack(spacing: 4) {
            Text(text).font(.subheadline.weight(an ? .semibold : .regular))
            if menue { Image(systemName: "chevron.down").font(.caption2.weight(.semibold)) }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 8)
        .foregroundStyle(an ? Color(.systemBackground) : .primary)
        .background(an ? AnyShapeStyle(Color.primary) : AnyShapeStyle(.regularMaterial), in: Capsule())
        .shadow(color: .black.opacity(0.12), radius: 6, y: 2)
    }

    // eine Karte unten im Daumenbereich: Legende, zwei leise Knöpfe, dann die eine Hauptaktion
    private var unten: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 16) {
                legende(anzahl(.HAENGT), "hängen", .HAENGT)
                legende(anzahl(.BESCHAEDIGT), "beschädigt", .BESCHAEDIGT)
                legende(anzahl(.ENTWENDET), "weg", .ENTWENDET)
            }
            HStack(spacing: 8) {
                Button { nav.zeige(.abhaengen) } label: { Text("Abhängen").frame(maxWidth: .infinity) }
                Button { nav.zeige(.material) } label: { Text("Übersicht").frame(maxWidth: .infinity) }
            }
            .buttonStyle(.bordered)
            .tint(.primary)
            HauptKnopf("Plakat hier setzen") { nav.zeige(.plakatSetzen) }
        }
        .padding(16)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 20))
        .shadow(color: .black.opacity(0.12), radius: 12, y: 4)
        .padding(.horizontal, 12)
        .padding(.bottom, 8)
    }

    private func legende(_ n: Int, _ text: String, _ s: PlakatStatus) -> some View {
        HStack(spacing: 5) {
            Circle().fill(s.farbe).frame(width: 10, height: 10)
            Text("\(n) \(text)").font(.footnote)
        }
        .accessibilityElement(children: .combine)
    }

    private func laden() async {
        do {
            // gefiltert wird lokal, das sind pro Abteilung ein paar hundert Plakate
            motive = try await m.plakate.motive()
            plakate = try await m.plakate.liste(m.gliederung)
            geladen = .now
            fehler = nil
            keinZugriff = false
        } catch {
            keinZugriff = error.verboten
            fehler = error.verboten ? nil : String(localized: "Plakate konnten nicht geladen werden. Prüf dein Netz und lade neu.")
        }
        kontingent = (try? await m.plakate.uebersicht(m.gliederung))?.kontingente.first { $0.art == "PLAKAT" }
    }
}
