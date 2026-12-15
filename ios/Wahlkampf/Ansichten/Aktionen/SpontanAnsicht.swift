import MapKit
import SwiftUI

private let spontanTypen: [(AktionsTyp, String)] = [
    (.PLAKATE, "Plakate hängen oder prüfen"),
    (.VERTEILEN, "Flyer, Zeitungen, Give-aways"),
    (.INFOSTAND, "Stand ohne lange Planung"),
    (.HAUSTUER, "Runde im eigenen Kiez"),
]

struct SpontanAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var schritt = 1
    @State private var typ: AktionsTyp?
    @State private var ort: Ort?
    @State private var adresse: String?
    @State private var inEinerStunde = false
    @State private var umkreis = true
    @State private var abteilung = false
    @State private var reichweite: Reichweite?
    @State private var uhrzeit = ""
    @State private var startet = false
    @State private var fehler = false
    @State private var kamera: MapCameraPosition = .userLocation(fallback: .region(.lichtenberg))

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 8) {
                ForEach(1...3, id: \.self) { i in
                    Capsule().fill(i <= schritt ? Color.rot : Color(.separator)).frame(height: 4)
                }
            }
            .padding(.horizontal, 20)
            .accessibilityElement()
            .accessibilityLabel("Schritt \(schritt) von 3")
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(schritt == 1 ? "Was machst du?" : schritt == 2 ? "Wo?" : "Wann?")
                        .font(.title2.bold())
                        .padding(.top, 16)
                    switch schritt {
                    case 1: typWahl
                    case 2: ortWahl
                    default: zeitWahl
                    }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 16)
            }
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle("Spontanaktion")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(schritt > 1)
        .toolbar {
            if schritt > 1 {
                ToolbarItem(placement: .cancellationAction) {
                    Button { schritt -= 1 } label: { Label("Zurück", systemImage: "chevron.backward") }
                }
            }
        }
        .untenKnopf {
            if schritt == 2 {
                HauptKnopf("Hier", aktiv: ort != nil) { hier() }
            } else if schritt == 3 {
                HauptKnopf("Aktion starten", laedt: startet) { starten() }
            }
        }
        .onChange(of: schritt) { _, s in if s == 2 && ort == nil { Task { await suchen() } } }
    }

    private var typWahl: some View {
        ForEach(spontanTypen, id: \.0) { t, unter in
            Button {
                typ = t
                schritt = 2
            } label: {
                HStack {
                    Zeile(titel: t == .PLAKATE ? "Plakatieren" : t.text, untertitel: unter, symbol: t.symbol)
                    Spacer()
                }
                .padding(14)
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
    }

    private var ortWahl: some View {
        VStack(alignment: .leading, spacing: 12) {
            Map(position: $kamera) {
                UserAnnotation()
            }
            .overlay { Nadel() }
            .mapControls { MapUserLocationButton() }
            .onMapCameraChange(frequency: .onEnd) { k in
                // Karte schieben verschiebt den Ort, wie bei einer Nadel in der Mitte
                let neu = Ort(lat: k.region.center.latitude, lon: k.region.center.longitude)
                ort = neu
                Task { adresse = await Standort.adresse(neu) }
            }
            .frame(height: 300)
            .clipShape(RoundedRectangle(cornerRadius: 16))
            Label(adresse ?? (ort == nil ? "Standort wird gesucht …" : "Unbekannte Straße"), systemImage: "mappin")
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            if m.standort.abgelehnt {
                Hinweis(text: "Ohne Standortfreigabe die Karte an die richtige Stelle schieben.", art: .warnung, symbol: "location.slash")
            }
            Text("Den Standort nutzen wir nur für diese Aktion. Kein Verlauf.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private var zeitWahl: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                wann("Jetzt", an: !inEinerStunde) { inEinerStunde = false }
                wann("In 1 Stunde", an: inEinerStunde) { inEinerStunde = true }
            }
            Text("Wer bekommt Bescheid?").font(.headline).padding(.top, 8)
            VStack(spacing: 0) {
                Toggle(isOn: $umkreis) {
                    VStack(alignment: .leading) {
                        Text("Mitglieder im Umkreis von 2 km")
                        Text("nur wer Spontan-Hinweise erlaubt hat").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                .padding(14)
                Divider().padding(.leading, 14)
                Toggle("Ganze Abteilung", isOn: $abteilung).padding(14)
            }
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            if let r = reichweite, r.ruhezeit {
                let abends = abteilung ? r.abteilungAbends : r.umkreisAbends
                Hinweis(text: "Es ist \(uhrzeit) Uhr. Wegen der Ruhezeit (21 bis 8 Uhr) erreicht der Hinweis jetzt nur \(abends) \(abends == 1 ? "Person" : "Personen"), die auch abends Nachrichten wollen.", art: .warnung)
            }
            if fehler {
                Hinweis(text: "Konnte nicht gestartet werden. Hast du Netz?", art: .warnung)
            }
        }
    }

    private func wann(_ text: LocalizedStringKey, an: Bool, _ aktion: @escaping () -> Void) -> some View {
        Button(action: aktion) {
            VStack(spacing: 8) {
                Image(systemName: "clock").font(.title3).foregroundStyle(an ? Color.rot : Color.primary)
                Text(text).font(.subheadline.weight(.semibold))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(an ? Color.rot : Color(.separator), lineWidth: an ? 2 : 1))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(an ? .isSelected : [])
    }

    private func suchen() async {
        guard let l = await m.standort.jetzt() else { return }
        ort = l.ort
        kamera = .region(MKCoordinateRegion(center: l.coordinate, latitudinalMeters: 600, longitudinalMeters: 600))
        adresse = await Standort.adresse(l.ort)
    }

    private func hier() {
        guard let ort else { return }
        schritt = 3
        uhrzeit = Zeit.uhrzeitGenau(.now)
        Task { reichweite = try? await m.nachrichten.reichweite(m.gliederung, ort) }
    }

    private func starten() {
        guard let typ, let ort else { return }
        startet = true
        fehler = false
        Task {
            defer { startet = false }
            do {
                let a = try await m.aktionen.spontan(Spontanaktion(gliederungId: m.gliederung, typ: typ, ort: ort, ortText: adresse, inEinerStunde: inEinerStunde, umkreis: umkreis, ganzeAbteilung: abteilung))
                nav.ersetzen(.aktion(a.id))
            } catch {
                fehler = true
            }
        }
    }
}
