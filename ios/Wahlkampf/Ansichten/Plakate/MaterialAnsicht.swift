import SwiftUI

struct MaterialAnsicht: View {
    @Environment(AppModell.self) private var m
    @State private var u: Uebersicht?
    @State private var fehler: String?
    @State private var datei: URL?
    @State private var exportFehler: String?

    var body: some View {
        Laden(wert: u, fehler: fehler, nochmal: { Task { await laden() } }) { u in
            List {
                Section("Material in der Abteilung") {
                    HStack(spacing: 28) {
                        zahl(u.bestellt, "bestellt")
                        zahl(u.haengen, "hängen")
                        zahl(u.uebrig, "übrig")
                    }
                    .padding(.vertical, 4)
                }
                if !u.kontingente.isEmpty {
                    Section("Genehmigtes Kontingent") {
                        ForEach(u.kontingente, id: \.self) { k in kontingent(k) }
                    }
                }
                ForEach(u.motivtausch, id: \.self) { t in
                    Hinweis(text: "Motivtausch ab \(Zeit.tagPunkt(t.ab)): \(t.alt) wird durch \(t.neu) ersetzt. \(t.betroffen) Plakate stehen auf der Tauschliste.", symbol: "arrow.triangle.2.circlepath")
                        .listRowInsets(EdgeInsets())
                        .listRowBackground(Color.clear)
                }
                if let exportFehler {
                    Hinweis(text: exportFehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
                Section {
                    Button { exportieren("csv") } label: {
                        Zeile(titel: "Nachweis für Ordnungsamt", untertitel: "CSV mit Standort und Datum", symbol: "square.and.arrow.up")
                    }
                    Button { exportieren("geojson") } label: {
                        Zeile(titel: "Als GeoJSON exportieren", untertitel: "für GIS und Bezirksamt", symbol: "square.and.arrow.up")
                    }
                }
                .tint(.primary)
            }
        }
        .navigationTitle("Plakate · Übersicht")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $datei) { TeilenBlatt(datei: $0).presentationDetents([.medium, .large]) }
        .task { await laden() }
    }

    private func zahl(_ n: Int, _ text: String) -> some View {
        VStack(alignment: .leading) {
            Text("\(n)").font(.title.bold()).monospacedDigit()
            Text(text).font(.footnote).foregroundStyle(.secondary)
        }
    }

    private func kontingent(_ k: Kontingent) -> some View {
        let anteil = k.genehmigt == 0 ? 1 : Double(k.genutzt) / Double(k.genehmigt)
        let farbe: Color = anteil >= 0.9 ? .orange : .green
        let name = switch k.art {
        case "GROSSFLAECHE": "Großflächen (Bezirk)"
        case "PLAKAT": "\(k.gliederung) · Plakate"
        default: "\(k.gliederung) · \(k.art)"
        }
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(name).font(.subheadline)
                Spacer()
                Text("\(k.genutzt) / \(k.genehmigt)").font(.subheadline.weight(.semibold)).foregroundStyle(farbe)
            }
            ProgressView(value: min(anteil, 1)).tint(farbe)
        }
        .padding(.vertical, 4)
    }

    private func laden() async {
        do {
            u = try await m.plakate.uebersicht(m.gliederung)
            fehler = nil
        } catch {
            fehler = fehlerText(error, "Übersicht konnte nicht geladen werden.")
        }
    }

    private func exportieren(_ art: String) {
        exportFehler = nil
        Task {
            do {
                let d = try await m.plakate.export(m.gliederung, art)
                datei = try exportDatei(d, "plakate-\(Zeit.tagText(.now)).\(art)")
            } catch {
                // Export gibt es nur für Koordination und Kampagnenleitung
                exportFehler = fehlerText(error, "Export hat nicht geklappt.")
            }
        }
    }
}
