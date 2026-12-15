import CoreTransferable
import SwiftUI
import UniformTypeIdentifiers

private let funktionen = [
    "KAMPAGNENLEITUNG": "Kampagnenleitung",
    "KOORDINATION": "Koordination",
    "MITGLIED": "Mitglied",
    "UNTERSTUETZER": "Unterstützung",
]

struct VisitenkarteAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav
    @State private var bearbeiten: Feld?
    @State private var wert = ""

    var body: some View {
        let karte = m.visitenkarte
        List {
            Section {
                VStack(alignment: .leading, spacing: 4) {
                    Text(karte.name).font(.title2.bold())
                    let oben = [karte.sichtbar(.FUNKTION), karte.sichtbar(.GLIEDERUNG)].compactMap { $0 }.joined(separator: " · ")
                    if !oben.isEmpty { Text(oben) }
                    let unten = [karte.sichtbar(.EMAIL), karte.sichtbar(.TELEFON), karte.sichtbar(.THEMEN).map { "Themen: \($0)" }].compactMap { $0 }.joined(separator: " · ")
                    if !unten.isEmpty { Text(unten).font(.subheadline).foregroundStyle(.secondary) }
                }
                .padding(.vertical, 6)
            } header: {
                Text("So sieht dein Gegenüber die Karte").textCase(nil)
            }
            Section("Was andere sehen dürfen") {
                HStack {
                    VStack(alignment: .leading) {
                        Text("Name")
                        Text("immer sichtbar").font(.subheadline).foregroundStyle(.secondary)
                    }
                    Spacer()
                    Image(systemName: "lock").foregroundStyle(.secondary)
                }
                ForEach(Feld.allCases, id: \.self) { feld in
                    HStack {
                        Button {
                            wert = karte.werte[feld] ?? ""
                            bearbeiten = feld
                        } label: {
                            VStack(alignment: .leading) {
                                Text(feld.text).foregroundStyle(.primary)
                                Text(karte.werte[feld]?.nilWennLeer ?? String(localized: "antippen zum Eintragen")).font(.subheadline).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        Toggle(feld.text, isOn: Binding(
                            get: { m.visitenkarte.frei.contains(feld) },
                            set: { an in if an { m.visitenkarte.frei.insert(feld) } else { m.visitenkarte.frei.remove(feld) } }
                        ))
                        .labelsHidden()
                    }
                }
            }
        }
        .navigationTitle("Meine Visitenkarte")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf { HauptKnopf("Karte teilen") { nav.zeige(.teilen) } }
        .alert(bearbeiten?.text ?? "", isPresented: Binding(get: { bearbeiten != nil }, set: { if !$0 { bearbeiten = nil } })) {
            TextField(bearbeiten?.text ?? "", text: $wert)
            Button("Übernehmen") {
                if let f = bearbeiten { m.visitenkarte.werte[f] = wert.trimmingCharacters(in: .whitespaces) }
                bearbeiten = nil
            }
            Button("Abbrechen", role: .cancel) { bearbeiten = nil }
        }
        .task {
            // beim ersten Mal aus dem Konto vorbelegen
            guard m.visitenkarte.name.isEmpty else { return }
            if m.ich == nil { await m.ichLaden() }
            guard let i = m.ich else { return }
            let r = i.rollen.first
            var werte: [Feld: String] = [:]
            if let r {
                werte[.FUNKTION] = funktionen[r.rolle] ?? r.rolle
                werte[.GLIEDERUNG] = r.gliederung
            }
            m.visitenkarte = Visitenkarte(name: i.name ?? String(localized: "Ich"), werte: werte)
        }
    }
}

struct VisitenkarteTeilenAnsicht: View {
    @Environment(AppModell.self) private var m
    @Environment(Navigation.self) private var nav

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                QRBild(text: vcard(m.visitenkarte))
                    .frame(width: 250, height: 250)
                    .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(.separator), lineWidth: 1))
                    .padding(.top, 8)
                Text("Zum Scannen hinhalten").font(.title2.bold())
                Text("Klappt mit jeder Kamera-App, auch ohne unsere App. Dein Gegenüber bekommt eine Kontaktkarte (vCard).")
                    .multilineTextAlignment(.center)
                    .foregroundStyle(.secondary)
                ShareLink(item: VCardDatei(text: vcard(m.visitenkarte), name: m.visitenkarte.name), preview: SharePreview(m.visitenkarte.name)) {
                    Label("Als Datei teilen", systemImage: "square.and.arrow.up")
                }
                .buttonStyle(.bordered)
                .tint(.primary)
            }
            .padding(.horizontal, 20)
            .frame(maxWidth: .infinity)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle("Visitenkarte teilen")
        .navigationBarTitleDisplayMode(.inline)
        .untenKnopf {
            Button { nav.zurueck() } label: { Text("Fertig").frame(maxWidth: .infinity) }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .tint(.primary)
        }
    }
}

/// vCard als .vcf, damit Mail und Messenger sie als Kontakt erkennen
struct VCardDatei: Transferable {
    let text: String
    let name: String

    static var transferRepresentation: some TransferRepresentation {
        DataRepresentation(exportedContentType: .vCard) { Data($0.text.utf8) }
            .suggestedFileName("Visitenkarte.vcf")
    }
}
