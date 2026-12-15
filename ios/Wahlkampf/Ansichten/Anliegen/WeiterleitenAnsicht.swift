import SwiftUI

struct WeiterleitenAnsicht: View {
    let id: String
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var a: Anliegen?
    @State private var stellen: [Zustaendig] = []
    @State private var gewaehlt: Zustaendig?
    @State private var fehler: String?
    @State private var ladeFehler: String?
    @State private var sendet = false

    var body: some View {
        Laden(wert: a, fehler: ladeFehler) { a in
            List {
                Section {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack(spacing: 8) {
                            Marke(text: statusText(a.status), farbe: .rot)
                            Text(a.thema).font(.subheadline.weight(.semibold))
                            if a.antwortGewuenscht { Marke(text: "Antwort gewünscht") }
                        }
                        Text(a.text)
                        Text([a.stimmbezirk.map { "Stimmbezirk \($0)" }, Quelle(rawValue: a.quelle)?.text, Zeit.tagKurz(a.erstellt)].compactMap { $0 }.joined(separator: " · "))
                            .font(.footnote).foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 4)
                }
                Section("Wer kümmert sich?") {
                    ForEach(stellen, id: \.self) { z in
                        Button { gewaehlt = z } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(z.name).fontWeight(.semibold)
                                    Text(z.beschreibung).font(.subheadline).foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: z == gewaehlt ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(z == gewaehlt ? Color.green : Color(.tertiaryLabel))
                                    .font(.title3)
                            }
                        }
                        .tint(.primary)
                        .accessibilityAddTraits(z == gewaehlt ? .isSelected : [])
                    }
                }
                Section {
                    HStack(spacing: 14) {
                        ForEach(["NEU", "WEITERGELEITET", "BEANTWORTET"], id: \.self) { s in
                            if s == a.status { Marke(text: statusText(s), farbe: .rot) } else { Text(statusText(s)).font(.caption).foregroundStyle(.secondary) }
                        }
                        Spacer()
                        Text(a.frist.map { "Frist bis \(Zeit.tagPunkt($0))" } ?? String(localized: "Frist 14 Tage")).font(.caption).foregroundStyle(.secondary)
                    }
                }
                if let fehler {
                    Hinweis(text: fehler, art: .warnung).listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
            }
        }
        .navigationTitle(a.map { "Anliegen #\($0.nummer)" } ?? String(localized: "Anliegen"))
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            HauptKnopf("Weiterleiten", aktiv: gewaehlt != nil, laedt: sendet) { weiterleiten() }
        }
        .task {
            do {
                a = try await m.anliegen.eins(id)
                stellen = (try? await m.anliegen.stellen(id)) ?? []
            } catch {
                ladeFehler = fehlerText(error, "Anliegen nicht gefunden.")
            }
        }
    }

    private func statusText(_ s: String) -> String { s.lowercased().replacingOccurrences(of: "_", with: " ") }

    private func weiterleiten() {
        guard let z = gewaehlt else { return }
        sendet = true
        Task {
            defer { sendet = false }
            do {
                _ = try await m.anliegen.weiterleiten(id, an: z)
                nav.zurueck()
            } catch {
                fehler = fehlerText(error, "Weiterleiten hat nicht geklappt.")
            }
        }
    }
}
