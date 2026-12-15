import Foundation
import Testing
@testable import Wahlkampf

@Suite("Daten")
struct DatenTests {
    @Test func fehlendeFelderBekommenVorgaben() throws {
        let json = """
        {"id":"a","gliederungId":"g","typ":"INFOSTAND","titel":"Stand",
         "beginn":"2026-12-19T09:00:00Z","ende":"2026-12-19T12:00:00.250Z",
         "schichten":[{"id":"s","beginn":"2026-12-19T09:00:00Z","ende":"2026-12-19T12:00:00Z","plaetze":3}]}
        """
        let a = try Json.lesen(Aktion.self, Data(json.utf8))
        #expect(a.sichtbarkeit == .GLIEDERUNG)
        #expect(a.spontan == false)
        #expect(a.schichten.first?.angemeldet == 0)
        #expect(a.frei == 3)
        #expect(a.binDabei == false)
        #expect(Zeit.zeitraum(a.beginn, a.ende) == "10–13 Uhr")
    }

    @Test func nullIstWieFehlend() throws {
        let json = #"{"id":"i","name":null,"rollen":null}"#
        let i = try Json.lesen(Ich.self, Data(json.utf8))
        #expect(i.name == nil)
        #expect(i.rollen.isEmpty)
    }

    @Test func hinUndZurueck() throws {
        let p = Plakat(id: "p", nummer: 7, gliederungId: "g", format: .A1, traeger: .LATERNE, lat: 52.5, lon: 13.4,
                       gesetztAm: Date(timeIntervalSince1970: 1_800_000_000.5), statusAm: Date(timeIntervalSince1970: 1_800_000_000))
        let zurueck = try Json.lesen(Plakat.self, try Json.schreiben(p))
        #expect(zurueck == p)
    }

    @Test func standEinerTuer() {
        var t = Tuer(id: "t", strasse: "Kaskelstr.", hausnr: "2", klingeln: 6, lat: 0, lon: 0, reihenfolge: 1)
        #expect(t.stand == "6 Haushalte")
        t.geoeffnet = 0
        #expect(t.stand == "niemand da")
        let b = Besuch(klingeln: 6, geoeffnet: 2, tueren: [AnDerTuer(ergebnis: .GESPRAECH), AnDerTuer(ergebnis: .GESPRAECH)])
        #expect(t.nach(b).stand == "2 von 6 offen · 2 Gespräche")
        #expect(t.adresse == "Kaskelstr. 2")
    }

    @Test func zeitIstBerlin() {
        // 23:30 UTC ist in Berlin schon der nächste Tag
        let d = Date(timeIntervalSince1970: 1_797_636_600)
        #expect(Zeit.uhrzeitGenau(d) == "0:30")
        #expect(Zeit.tagKurz(d) == "Sa, 19.12.")
        #expect(Zeit.tagLang(d) == "Samstag, 19. Dezember")
        #expect(Zeit.tagPunkt("2026-02-03") == "03.02.")
    }

    @Test func vcardNurMitFreigegebenenFeldern() {
        let k = Visitenkarte(
            name: "Helga Meier",
            werte: [.EMAIL: "helga@beispiel.de", .TELEFON: "0151 2345678", .GLIEDERUNG: "Abt. Friedrichsfelde; Rummelsburg"],
            frei: [.EMAIL, .GLIEDERUNG]
        )
        let v = vcard(k)
        #expect(v.hasPrefix("BEGIN:VCARD\r\nVERSION:4.0\r\nFN:Helga Meier\r\nN:Meier;Helga;;;\r\n"))
        #expect(v.contains("ORG:Abt. Friedrichsfelde\\; Rummelsburg\r\n"))
        #expect(v.contains("EMAIL:helga@beispiel.de"))
        #expect(!v.contains("TEL"))
        #expect(v.hasSuffix("END:VCARD\r\n"))
    }

    @Test func visitenkarteMitFeldernAlsSchluessel() throws {
        let k = Visitenkarte(name: "Tom", werte: [.SIGNAL: "+49 151"])
        let text = String(decoding: try Json.schreiben(k), as: UTF8.self)
        #expect(text.contains(#""werte":{"SIGNAL":"+49 151"}"#))
        #expect(try Json.lesen(Visitenkarte.self, Data(text.utf8)) == k)
    }
}
