import MapKit
import SwiftUI

extension ShapeStyle where Self == Color {
    /// #E2000F, nur für Akzente: Symbole, Rahmen, der eine Hauptknopf
    static var rot: Color { Color(red: 226 / 255, green: 0, blue: 15 / 255) }
}

enum HinweisArt {
    case info, ok, warnung

    var farbe: Color {
        switch self {
        case .info: .blue
        case .ok: .green
        case .warnung: .orange
        }
    }

    var symbol: String {
        switch self {
        case .info: "info.circle"
        case .ok: "checkmark.shield"
        case .warnung: "exclamationmark.triangle"
        }
    }
}

/// Farbe nur am Symbol, bei Warnungen auch am Rahmen. Keine farbigen Flächen.
struct Hinweis: View {
    let text: String
    var art: HinweisArt = .info
    var symbol: String?
    var knopf: String?
    var aktion: () -> Void = {}

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: symbol ?? art.symbol)
                .foregroundStyle(art.farbe)
                .font(.body)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 10) {
                Text(text).font(.subheadline).fixedSize(horizontal: false, vertical: true)
                if let knopf {
                    Button(knopf, action: aktion).buttonStyle(.bordered).controlSize(.small)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .strokeBorder(art == .warnung ? art.farbe.opacity(0.6) : Color(.separator), lineWidth: 1)
        )
    }
}

/// Der eine rote Knopf je Ansicht
struct HauptKnopf: View {
    let titel: LocalizedStringKey
    var aktiv = true
    var laedt = false
    let aktion: () -> Void

    init(_ titel: LocalizedStringKey, aktiv: Bool = true, laedt: Bool = false, aktion: @escaping () -> Void) {
        self.titel = titel
        self.aktiv = aktiv
        self.laedt = laedt
        self.aktion = aktion
    }

    var body: some View {
        Button(action: aktion) {
            ZStack {
                Text(titel).opacity(laedt ? 0 : 1)
                if laedt { ProgressView().tint(.white) }
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .controlSize(.large)
        .disabled(!aktiv || laedt)
    }
}

/// Knopf unten am Rand, über dem Inhalt. Ohne Knopf auch keine leere Leiste.
struct UntenKnopf<Inhalt: View>: ViewModifier {
    let zeigen: Bool
    @ViewBuilder let inhalt: () -> Inhalt

    func body(content: Content) -> some View {
        content.safeAreaInset(edge: .bottom) {
            if zeigen {
                VStack(spacing: 8) { inhalt() }
                    .padding(.horizontal, 20)
                    .padding(.top, 12)
                    .padding(.bottom, 8)
                    .background(.bar)
            }
        }
    }
}

extension View {
    func untenKnopf<I: View>(zeigen: Bool = true, @ViewBuilder _ inhalt: @escaping () -> I) -> some View {
        modifier(UntenKnopf(zeigen: zeigen, inhalt: inhalt))
    }
}

/// kleine Marke mit Rahmen, z. B. „öffentlich“ oder „angemeldet“
struct Marke: View {
    let text: String
    var farbe: Color = .secondary

    var body: some View {
        Text(text)
            .font(.caption2.weight(.medium))
            .foregroundStyle(farbe)
            .padding(.horizontal, 7)
            .padding(.vertical, 2)
            .overlay(Capsule().strokeBorder(farbe.opacity(0.5), lineWidth: 1))
    }
}

/// Symbol in einem Quadrat mit Rahmen, links in Zeilen
struct Symbol: View {
    let name: String
    var farbe: Color = .rot

    var body: some View {
        Image(systemName: name)
            .font(.system(size: 16, weight: .medium))
            .foregroundStyle(farbe)
            .frame(width: 32, height: 32)
            .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(Color(.separator), lineWidth: 1))
            .accessibilityHidden(true)
    }
}

/// Zeile mit Symbol, Titel und Untertitel für Listen
struct Zeile: View {
    let titel: String
    var untertitel: String?
    var symbol: String?
    var farbe: Color = .rot

    var body: some View {
        HStack(spacing: 12) {
            if let symbol { Symbol(name: symbol, farbe: farbe) }
            VStack(alignment: .leading, spacing: 2) {
                Text(titel).foregroundStyle(.primary)
                if let untertitel, !untertitel.isEmpty {
                    Text(untertitel).font(.subheadline).foregroundStyle(.secondary)
                }
            }
        }
        .padding(.vertical, 2)
    }
}

/// Großer Zähler für Strichliste, Nachbereitung und Haustür. Groß, damit es mit einer Hand geht (BF-03).
struct Zaehler: View {
    let titel: String
    let wert: Int
    var schritt = 1
    var minimum = 0
    var maximum = Int.max
    let aendern: (Int) -> Void

    var body: some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                Text(titel).font(.subheadline).foregroundStyle(.secondary)
                Text("\(wert)")
                    .font(.system(size: 40, weight: .bold, design: .rounded))
                    .monospacedDigit()
                    .contentTransition(.numericText())
            }
            Spacer()
            Button { aendern(-schritt) } label: {
                Image(systemName: "minus").font(.title3).frame(width: 52, height: 52)
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.roundedRectangle(radius: 12))
            .tint(.primary)
            .disabled(wert - schritt < minimum)
            .accessibilityLabel("\(titel) weniger")
            Button { aendern(schritt) } label: {
                Image(systemName: "plus").font(.title.weight(.semibold)).frame(width: 64, height: 64)
            }
            .buttonStyle(.plain)
            .foregroundStyle(.rot)
            .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(.rot, lineWidth: 1.5))
            .contentShape(RoundedRectangle(cornerRadius: 14))
            .disabled(wert + schritt > maximum)
            .accessibilityLabel("\(titel) mehr")
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
        .sensoryFeedback(.increase, trigger: wert)
    }
}

/// Lädt, Fehler oder Inhalt. Fehlertexte sagen, was man tun kann.
struct Laden<T, Inhalt: View>: View {
    let wert: T?
    let fehler: String?
    var nochmal: (() -> Void)?
    @ViewBuilder let inhalt: (T) -> Inhalt

    var body: some View {
        if let wert {
            inhalt(wert)
        } else if let fehler {
            ContentUnavailableView {
                Label("Nicht geladen", systemImage: "wifi.exclamationmark")
            } description: {
                Text(fehler)
            } actions: {
                if let nochmal { Button("Nochmal versuchen", action: nochmal).buttonStyle(.bordered) }
            }
        } else {
            ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }
}

/// Auswahl aus wenigen Werten als Kapseln, z. B. Filter
struct Kapseln<W: Hashable>: View {
    let werte: [W]
    let text: (W) -> String
    let gewaehlt: (W) -> Bool
    let waehlen: (W) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(werte, id: \.self) { w in
                    let an = gewaehlt(w)
                    Button { waehlen(w) } label: {
                        Text(text(w))
                            .font(.subheadline.weight(an ? .semibold : .regular))
                            .padding(.horizontal, 14)
                            .padding(.vertical, 7)
                            .foregroundStyle(an ? Color(.systemBackground) : .primary)
                            .background(an ? Color.primary : Color(.tertiarySystemFill), in: Capsule())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(an ? .isSelected : [])
                }
            }
            .padding(.vertical, 2)
        }
    }
}

extension AktionsTyp {
    var symbol: String {
        switch self {
        case .INFOSTAND: "tent"
        case .HAUSTUER: "door.left.hand.closed"
        case .PLAKATE: "doc.richtext"
        case .VERTEILEN: "envelope"
        case .VERANSTALTUNG: "person.3"
        }
    }
}

/// eine Aktion in Listen, mit Zeitraum und freien Plätzen
struct AktionZeile: View {
    let aktion: Aktion

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Symbol(name: aktion.typ.symbol)
            VStack(alignment: .leading, spacing: 4) {
                Text(aktion.titel)
                Text(unter).font(.subheadline).foregroundStyle(.secondary)
                if aktion.sichtbarkeit != .GLIEDERUNG || aktion.binDabei {
                    HStack(spacing: 6) {
                        if aktion.sichtbarkeit != .GLIEDERUNG {
                            Marke(text: aktion.sichtbarkeit.text, farbe: aktion.sichtbarkeit == .OEFFENTLICH ? .green : .secondary)
                        }
                        if aktion.binDabei { Marke(text: "angemeldet", farbe: .blue) }
                    }
                }
            }
        }
        .padding(.vertical, 2)
    }

    private var unter: String {
        var t = Zeit.zeitraum(aktion.beginn, aktion.ende)
        if !aktion.schichten.isEmpty { t += aktion.frei > 0 ? " · \(aktion.frei) Plätze frei" : " · voll" }
        return t
    }
}

/// Fehlertext für Aufrufe, die ohne Netz nicht gehen
func fehlerText(_ e: Error, _ sonst: String) -> String {
    if e.offline { return "Kein Netz. Das geht nur online." }
    if e.verboten { return "Das darf deine Rolle nicht." }
    return sonst
}

extension MKCoordinateRegion {
    /// Friedrichsfelde, wenn es noch keinen Standort gibt
    static var lichtenberg: MKCoordinateRegion {
        MKCoordinateRegion(center: CLLocationCoordinate2D(latitude: 52.5065, longitude: 13.5105), latitudinalMeters: 1500, longitudinalMeters: 1500)
    }
}

/// Nadel in der Kartenmitte. Die Spitze sitzt genau auf dem Mittelpunkt.
struct Nadel: View {
    var body: some View {
        Image(systemName: "mappin")
            .font(.system(size: 34, weight: .semibold))
            .foregroundStyle(.rot)
            .shadow(color: .black.opacity(0.25), radius: 2, y: 1)
            .offset(y: -17)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }
}
