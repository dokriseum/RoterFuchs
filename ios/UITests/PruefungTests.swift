import XCTest

/// Prüflauf für den Testbericht in docs/testbericht.md.
///
/// Geht die Kernabläufe der Offline-Demo durch, misst Zeiten und Tipps,
/// lässt auf jedem Bildschirm den Barrierefreiheits-Audit von Xcode laufen
/// und hängt alles als Text an das Testergebnis. Befunde aus dem Audit lassen
/// den Test nicht scheitern, sie landen in „befund-*.txt“.
final class PruefungTests: XCTestCase {
    /// Der Audit ruft den Handler synchron auf, mehr als ein Faden schreibt hier nie
    private final class Sammler: @unchecked Sendable {
        var zeilen: [String] = []
        var bildschirme = 0
    }

    private let sammler = Sammler()
    private var tipps = 0

    override func setUp() {
        continueAfterFailure = false
    }

    // MARK: Hilfen

    private func starten(_ darstellung: String, schrift: String? = nil) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-demoNeu", "-darstellung", darstellung, "-AppleLanguages", "(de)", "-AppleLocale", "de_DE"]
        if let schrift { app.launchArguments += ["-UIPreferredContentSizeCategoryName", schrift] }
        app.launch()
        addUIInterruptionMonitor(withDescription: "Systemdialog") { alarm in
            for t in ["Beim Verwenden der App erlauben", "Allow While Using App", "Erlauben", "Allow", "OK"] where alarm.buttons[t].exists {
                alarm.buttons[t].tap()
                return true
            }
            return false
        }
        return app
    }

    private func knopf(_ app: XCUIApplication, _ anfang: String) -> XCUIElement {
        app.buttons.matching(NSPredicate(format: "label BEGINSWITH %@", anfang)).firstMatch
    }

    private func tippen(_ e: XCUIElement, _ warten: TimeInterval = 5) {
        XCTAssertTrue(e.waitForExistence(timeout: warten), "nicht gefunden: \(e)")
        e.tap()
        tipps += 1
    }

    /// Schalter in einer Form: Tippen auf die Beschriftung schaltet unter iOS nicht, nur der Schalter selbst
    private func schalten(_ e: XCUIElement) {
        XCTAssertTrue(e.waitForExistence(timeout: 5), "nicht gefunden: \(e)")
        e.coordinate(withNormalizedOffset: CGVector(dx: 0.93, dy: 0.5)).tap()
        tipps += 1
    }

    private func stupsen(_ app: XCUIApplication) {
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.015)).tap()
        sleep(1)
    }

    private func foto(_ app: XCUIApplication, _ name: String) {
        let a = XCTAttachment(screenshot: app.screenshot())
        a.name = name
        a.lifetime = .keepAlways
        add(a)
    }

    private func text(_ name: String, _ inhalt: String) {
        let a = XCTAttachment(string: inhalt)
        a.name = name
        a.lifetime = .keepAlways
        add(a)
    }

    private nonisolated static func art(_ t: XCUIAccessibilityAuditType) -> String {
        let namen: [(XCUIAccessibilityAuditType, String)] = [
            (.contrast, "Kontrast"), (.elementDetection, "Element"), (.hitRegion, "Zielgröße"),
            (.sufficientElementDescription, "Beschriftung"), (.dynamicType, "Schriftgröße"),
            (.textClipped, "Text abgeschnitten"), (.trait, "Rolle"),
        ]
        return namen.filter { t.contains($0.0) }.map(\.1).joined(separator: "+").nilWennLeer ?? "Sonstiges"
    }

    /// Audit auf dem aktuellen Bildschirm, Befunde nur sammeln
    private func pruefen(_ app: XCUIApplication, _ bildschirm: String, _ arten: XCUIAccessibilityAuditType = .all) {
        sammler.bildschirme += 1
        let s = sammler
        do {
            try app.performAccessibilityAudit(for: arten) { @Sendable issue in
                let e = issue.element
                let wer = [e?.identifier, e?.label].compactMap { $0?.nilWennLeer }.first ?? "ohne Namen"
                s.zeilen.append("\(bildschirm)\t\(Self.art(issue.auditType))\t\(wer)\t\(issue.compactDescription)")
                return true
            }
        } catch {
            s.zeilen.append("\(bildschirm)\tAudit lief nicht\t-\t\(error.localizedDescription)")
        }
    }

    private func befundeAblegen(_ name: String) {
        text("befund-\(name)", "Bildschirme geprüft: \(sammler.bildschirme)\nBefunde: \(sammler.zeilen.count)\n\n"
            + "Bildschirm\tArt\tElement\tBeschreibung\n" + sammler.zeilen.joined(separator: "\n"))
    }

    private func anmelden(_ app: XCUIApplication, _ kennung: String) {
        tippen(app.buttons["Offline-Demo ohne Server"], 10)
        tippen(app.buttons["demo-\(kennung)"])
        if app.buttons["Weiter"].waitForExistence(timeout: 3) { tippen(app.buttons["Weiter"]) }
        XCTAssertTrue(knopf(app, "Plakat setzen").waitForExistence(timeout: 10))
        stupsen(app)
    }

    private func zurueck(_ app: XCUIApplication) {
        tippen(app.navigationBars.buttons.firstMatch)
        sleep(1)
    }

    // MARK: Barrierefreiheit hell und dunkel

    func testAuditHell() { audit("HELL", "hell") }

    func testAuditDunkel() { audit("DUNKEL", "dunkel") }

    private func audit(_ d: String, _ n: String) {
        let app = starten(d)
        XCTAssertTrue(app.buttons["Offline-Demo ohne Server"].waitForExistence(timeout: 10))
        pruefen(app, "Anmeldung")
        anmelden(app, "helga")
        pruefen(app, "Heute")

        app.tabBars.buttons["Karte"].firstMatch.tap()
        sleep(3)
        stupsen(app)
        pruefen(app, "Karte")
        tippen(app.buttons["Plakat hier setzen"])
        sleep(2)
        pruefen(app, "Plakat Position")
        tippen(app.buttons["Position passt"])
        sleep(1)
        pruefen(app, "Plakat Angaben")
        zurueck(app)
        zurueck(app)

        app.tabBars.buttons["Aktionen"].firstMatch.tap()
        sleep(1)
        pruefen(app, "Aktionen")
        tippen(app.buttons.matching(NSPredicate(format: "label CONTAINS 'Nöldnerplatz'")).firstMatch)
        sleep(1)
        pruefen(app, "Aktion")
        zurueck(app)

        app.tabBars.buttons["Kontakte"].firstMatch.tap()
        sleep(1)
        pruefen(app, "Kontakte")
        tippen(knopf(app, "Meine Visitenkarte"))
        sleep(1)
        pruefen(app, "Visitenkarte")
        zurueck(app)

        app.tabBars.buttons["Mehr"].firstMatch.tap()
        sleep(1)
        pruefen(app, "Mehr")
        for (zeile, name) in [("Benachrichtigungen", "Benachrichtigungen"), ("Ohne Netz", "Abgleich"),
                              ("Material", "Material"), ("Standorte", "Standorte"), ("Konto", "Konto")] {
            tippen(knopf(app, zeile))
            sleep(2)
            pruefen(app, name)
            zurueck(app)
        }

        app.tabBars.buttons["Heute"].firstMatch.tap()
        tippen(knopf(app, "Haustür starten"))
        XCTAssertTrue(app.buttons["Route starten"].waitForExistence(timeout: 5))
        pruefen(app, "Haustür")
        tippen(app.buttons["Route starten"])
        sleep(1)
        pruefen(app, "Laufroute")
        tippen(knopf(app, "Nächstes Haus"))
        sleep(1)
        pruefen(app, "Tür zählen")
        tippen(app.buttons["Davon aufgemacht mehr"].firstMatch)
        tippen(knopf(app, "Weiter zu Tür"))
        sleep(1)
        pruefen(app, "Tür Ergebnis")
        tippen(knopf(app, "Gespräch"))
        sleep(1)
        pruefen(app, "Tür Frage")
        foto(app, "\(n)-pruef-tuer-frage")

        befundeAblegen(n)
    }

    // MARK: Schrift auf etwa 200 %

    /// AX2 entspricht etwa 200 % der Standardgröße (Fließtext 33 statt 17 pt)
    func testGrosseSchrift() {
        let app = starten("HELL", schrift: "UICTContentSizeCategoryAccessibilityL")
        let nurText: XCUIAccessibilityAuditType = [.dynamicType, .textClipped]
        XCTAssertTrue(app.buttons["Offline-Demo ohne Server"].waitForExistence(timeout: 10))
        foto(app, "gross-01-anmeldung")
        pruefen(app, "Anmeldung", nurText)
        anmelden(app, "helga")
        foto(app, "gross-02-heute")
        pruefen(app, "Heute", nurText)

        app.tabBars.buttons["Aktionen"].firstMatch.tap()
        sleep(1)
        foto(app, "gross-03-aktionen")
        pruefen(app, "Aktionen", nurText)

        app.tabBars.buttons["Karte"].firstMatch.tap()
        sleep(3)
        stupsen(app)
        foto(app, "gross-04-karte")
        pruefen(app, "Karte", nurText)

        app.tabBars.buttons["Heute"].firstMatch.tap()
        tippen(knopf(app, "Haustür starten"))
        tippen(app.buttons["Route starten"])
        tippen(knopf(app, "Nächstes Haus"))
        sleep(1)
        foto(app, "gross-05-tuer")
        pruefen(app, "Tür zählen", nurText)

        befundeAblegen("gross")
    }

    // MARK: Zeiten und Tipps in den Kernabläufen

    /// PER-05: Plakat setzen. Gemessen ab „Heute“ nach der Anmeldung bis zur Bestätigung.
    func testPlakatSetzenDauer() {
        let app = starten("HELL")
        anmelden(app, "helga")
        // einmal vorher die Karte laden, sonst misst der Test das erste Laden der Kacheln
        app.tabBars.buttons["Karte"].firstMatch.tap()
        sleep(3)
        stupsen(app)
        app.tabBars.buttons["Heute"].firstMatch.tap()
        sleep(1)

        tipps = 0
        let start = Date()
        tippen(knopf(app, "Plakat setzen"))
        tippen(app.buttons["Plakat hier setzen"])
        tippen(app.buttons["Position passt"])
        tippen(app.buttons["Plakat speichern"])
        let fertig = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Gespeichert'")).firstMatch
        XCTAssertTrue(fertig.waitForExistence(timeout: 10))
        let dauer = Date().timeIntervalSince(start)
        foto(app, "zeit-plakat-gespeichert")
        text("messung-plakat", String(format: "Plakat setzen: %.1f s, %d Tipps (ab Heute, Karte vorgeladen, Simulator)", dauer, tipps))
    }

    /// AKT-07: Spontanaktion in höchstens 3 Schritten
    func testSpontanaktion() {
        let app = starten("HELL")
        anmelden(app, "mehmet")
        tipps = 0
        let start = Date()
        tippen(knopf(app, "Spontanaktion"))
        foto(app, "spontan-1-was")
        tippen(knopf(app, "Plakatieren"))
        sleep(3)
        foto(app, "spontan-2-wo")
        let hier = app.buttons["Hier"]
        XCTAssertTrue(hier.waitForExistence(timeout: 5))
        // „Hier“ ist erst aktiv, wenn die Karte einen Ort hat
        let aktiv = expectation(for: NSPredicate(format: "isEnabled == true"), evaluatedWith: hier)
        wait(for: [aktiv], timeout: 15)
        tippen(hier)
        sleep(1)
        foto(app, "spontan-3-wann")
        tippen(app.buttons["Aktion starten"])
        sleep(2)
        let dauer = Date().timeIntervalSince(start)
        foto(app, "spontan-4-gestartet")
        text("messung-spontan", String(format: "Spontanaktion: %.1f s, %d Tipps (ab Heute, Simulator)", dauer, tipps))
    }

    /// AKT-04, BF-04: Gast meldet sich ohne Konto an, auch in Leichter Sprache
    func testGastOhneKonto() {
        let app = starten("HELL")
        tipps = 0
        let start = Date()
        // in der Demo-App geht „Ohne Konto mitmachen“ ins echte Netz, der Gast der Demo sitzt im Testkonten-Blatt
        tippen(app.buttons["Offline-Demo ohne Server"], 10)
        tippen(app.buttons["demo-gast"])
        sleep(2)
        foto(app, "gast-1-liste")
        schalten(app.switches["Leichte Sprache"].firstMatch)
        sleep(1)
        foto(app, "gast-2-leicht")
        tippen(app.buttons.matching(NSPredicate(format: "label CONTAINS 'Wochenmarkt' OR label CONTAINS 'Infostand'")).firstMatch)
        sleep(1)
        let vorname = app.textFields["Vorname"]
        tippen(vorname)
        vorname.typeText("Ayşe")
        let kontakt = app.textFields["E-Mail oder Telefon"]
        tippen(kontakt)
        kontakt.typeText("ayse@example.org\n")
        sleep(1)
        schalten(app.switches.element(boundBy: 1))
        foto(app, "gast-3-formular")
        tippen(app.buttons["Anmelden"])
        let danke = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Danke' OR label BEGINSWITH 'Fast geschafft'")).firstMatch
        XCTAssertTrue(danke.waitForExistence(timeout: 10))
        let dauer = Date().timeIntervalSince(start)
        foto(app, "gast-4-danke")
        text("messung-gast", String(format: "Gast-Anmeldung: %.1f s, %d Tipps plus Tippen von Vorname und Kontakt (Simulator)", dauer, tipps))
    }

    /// RUE-01 bis RUE-03: Anliegen mit Einwilligung
    func testAnliegenMitEinwilligung() {
        let app = starten("HELL")
        anmelden(app, "helga")
        tipps = 0
        let start = Date()
        tippen(knopf(app, "Anliegen erfassen"))
        let feld = app.textFields["Kurz in eigenen Worten"]
        tippen(feld)
        feld.typeText("Bushaltestelle ohne Dach")
        // Die Tastatur hat kein „Fertig“ und verdeckt den Schalter. Weg geht sie nur durch Wischen.
        app.otherElements.firstMatch.swipeDown()
        sleep(1)
        schalten(app.switches.firstMatch)
        sleep(2)
        foto(app, "anliegen-1-einwilligung")
        let vn = app.textFields["Vorname"]
        tippen(vn)
        vn.typeText("Ali")
        let kw = app.textFields["Telefon oder E-Mail"]
        tippen(kw)
        kw.typeText("0301234567")
        app.otherElements.firstMatch.swipeDown()
        sleep(1)
        schalten(app.switches["Ich bin einverstanden."].firstMatch)
        tippen(knopf(app, "Bestätigt"))
        sleep(1)
        foto(app, "anliegen-2-zurueck")
        tippen(knopf(app, "Speichern und weiterleiten"))
        sleep(2)
        let dauer = Date().timeIntervalSince(start)
        foto(app, "anliegen-3-weiterleiten")
        text("messung-anliegen", String(format: "Anliegen mit Einwilligung: %.1f s, %d Tipps plus Texteingabe (Simulator)", dauer, tipps))
    }
}

private extension String {
    var nilWennLeer: String? { isEmpty ? nil : self }
}
