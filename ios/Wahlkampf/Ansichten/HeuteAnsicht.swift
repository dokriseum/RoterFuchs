import SwiftUI

struct HeuteAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var heute: [Aktion] = []

    private var gruss: String {
        switch Zeit.stunde(.now) {
        case 4...10: String(localized: "Guten Morgen")
        case 11...17: String(localized: "Hallo")
        default: String(localized: "Guten Abend")
        }
    }

    var body: some View {
        let wartend = m.abgleich.wartend.count
        let konflikte = m.abgleich.konflikte.count
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if konflikte > 0 {
                    Button { nav.zeige(.abgleich) } label: {
                        Hinweis(text: konflikte == 1 ? "Ein Konflikt beim Abgleich. Bitte entscheiden." : "\(konflikte) Konflikte beim Abgleich. Bitte entscheiden.", art: .warnung)
                    }
                    .buttonStyle(.plain)
                }
                if wartend > 0 {
                    Button { nav.zeige(.abgleich) } label: {
                        Hinweis(text: "Offline · \(wartend) \(wartend == 1 ? "Eintrag wartet" : "Einträge warten") auf Netz", art: .warnung, symbol: "wifi.slash")
                    }
                    .buttonStyle(.plain)
                }
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                    Kachel(titel: "Plakat setzen", symbol: "doc.richtext") { nav.wechseln(.karte) }
                    Kachel(titel: "Spontanaktion", symbol: "bolt") { nav.zeige(.spontan) }
                    Kachel(titel: "Haustür starten", symbol: "door.left.hand.closed") { nav.zeige(.haustuer) }
                    Kachel(titel: "Anliegen erfassen", symbol: "bubble.left") { nav.zeige(.anliegen(.HAUSTUER)) }
                }
                Text("Heute in deiner Nähe")
                    .font(.title3.bold())
                    .padding(.top, 16)
                if heute.isEmpty {
                    Text("Heute ist nichts geplant. Unter „Aktionen“ stehen die nächsten Tage.")
                        .foregroundStyle(.secondary)
                } else {
                    VStack(spacing: 0) {
                        ForEach(heute) { a in
                            Button { nav.zeige(.aktion(a.id)) } label: {
                                HStack {
                                    AktionZeile(aktion: a)
                                    Spacer()
                                    Image(systemName: "chevron.forward").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary)
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 10)
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            if a.id != heute.last?.id { Divider().padding(.leading, 60) }
                        }
                    }
                    .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
                }
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 24)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(m.ich?.name.flatMap { $0.split(separator: " ").first }.map { "\(gruss), \($0)" } ?? gruss)
        .task(id: m.gliederung) { await laden() }
        .refreshable { await laden() }
    }

    private func laden() async {
        guard let l = try? await m.aktionen.liste(m.gliederung) else { return }
        heute = l.filter { Zeit.gleicherTag($0.beginn, .now) }
    }
}

private struct Kachel: View {
    let titel: LocalizedStringKey
    let symbol: String
    let aktion: () -> Void

    var body: some View {
        Button(action: aktion) {
            VStack(alignment: .leading, spacing: 12) {
                Image(systemName: symbol)
                    .font(.system(size: 20, weight: .medium))
                    .foregroundStyle(.rot)
                    .frame(width: 44, height: 44)
                    .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Color(.separator), lineWidth: 1))
                Spacer(minLength: 0)
                Text(titel).font(.headline).multilineTextAlignment(.leading).foregroundStyle(.primary)
            }
            .frame(maxWidth: .infinity, minHeight: 112, alignment: .leading)
            .padding(16)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color(.separator), lineWidth: 0.5))
        }
        .buttonStyle(.plain)
    }
}
