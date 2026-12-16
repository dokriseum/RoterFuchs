import XCTest

/// Geht mit der Offline-Demo einmal durch die App und legt Bildschirmfotos ab,
/// hell und dunkel. Die Fotos landen im Testergebnis (xcresult).
final class RundgangTests: XCTestCase {
    override func setUp() {
        continueAfterFailure = false
    }

    private func starten(_ darstellung: String) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-demoNeu", "-darstellung", darstellung, "-AppleLanguages", "(de)", "-AppleLocale", "de_DE"]
        app.launch()
        // Systemdialoge (Standort, Mitteilungen) einfach erlauben
        addUIInterruptionMonitor(withDescription: "Systemdialog") { alarm in
            for t in ["Beim Verwenden der App erlauben", "Allow While Using App", "Erlauben", "Allow", "OK"] where alarm.buttons[t].exists {
                alarm.buttons[t].tap()
                return true
            }
            return false
        }
        return app
    }

    private func foto(_ app: XCUIApplication, _ name: String) {
        let a = XCTAttachment(screenshot: app.screenshot())
        a.name = name
        a.lifetime = .keepAlways
        add(a)
    }

    /// Tippt oben auf die Statusleiste, damit der Interruption-Monitor
    /// einen offenen Systemdialog wegklickt. Mitten ins Bild träfe einen Knopf.
    private func stupsen(_ app: XCUIApplication) {
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.015)).tap()
        sleep(1)
    }

    private func reiter(_ app: XCUIApplication, _ name: String) {
        app.tabBars.buttons[name].firstMatch.tap()
    }

    private func anmelden(_ app: XCUIApplication, _ kennung: String) {
        XCTAssertTrue(app.buttons["Offline-Demo ohne Server"].waitForExistence(timeout: 10))
        app.buttons["Offline-Demo ohne Server"].tap()
        XCTAssertTrue(app.buttons["demo-\(kennung)"].waitForExistence(timeout: 5))
        app.buttons["demo-\(kennung)"].tap()
    }

    func testRundgangHell() { rundgang("HELL") }

    func testRundgangDunkel() { rundgang("DUNKEL") }

    private func rundgang(_ d: String) {
        let app = starten(d)
        let n = d.lowercased()
        XCTAssertTrue(app.buttons["Offline-Demo ohne Server"].waitForExistence(timeout: 10))
        foto(app, "\(n)-01-anmeldung")
        app.buttons["Offline-Demo ohne Server"].tap()
        XCTAssertTrue(app.buttons["demo-helga"].waitForExistence(timeout: 5))
        foto(app, "\(n)-02-testkonten")
        app.buttons["demo-helga"].tap()

        // eventuell erst die Gliederung wählen
        if app.buttons["Weiter"].waitForExistence(timeout: 3) {
            foto(app, "\(n)-03-gliederung")
            app.buttons["Weiter"].tap()
        }
        XCTAssertTrue(app.buttons["Plakat setzen"].waitForExistence(timeout: 10))
        stupsen(app)
        foto(app, "\(n)-04-heute")

        reiter(app, "Karte")
        sleep(3)
        stupsen(app)
        foto(app, "\(n)-05-karte")
        app.buttons["Plakat hier setzen"].tap()
        sleep(2)
        foto(app, "\(n)-06-plakat-setzen")
        app.buttons["Position passt"].tap()
        sleep(1)
        foto(app, "\(n)-07-plakat-angaben")
        app.navigationBars.buttons.firstMatch.tap()
        app.navigationBars.buttons.firstMatch.tap()

        reiter(app, "Aktionen")
        sleep(1)
        foto(app, "\(n)-08-aktionen")
        let aktion = app.buttons.matching(NSPredicate(format: "label CONTAINS 'Nöldnerplatz'")).firstMatch
        XCTAssertTrue(aktion.waitForExistence(timeout: 5))
        aktion.tap()
        XCTAssertTrue(app.navigationBars.buttons.firstMatch.waitForExistence(timeout: 5))
        sleep(1)
        foto(app, "\(n)-09-aktion")
        app.navigationBars.buttons.firstMatch.tap()

        reiter(app, "Kontakte")
        sleep(1)
        foto(app, "\(n)-10-kontakte")

        reiter(app, "Mehr")
        sleep(1)
        foto(app, "\(n)-11-mehr")
        app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Ohne Netz und Abgleich'")).firstMatch.tap()
        sleep(1)
        foto(app, "\(n)-12-abgleich")
        app.navigationBars.buttons.firstMatch.tap()

        reiter(app, "Heute")
        app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Haustür starten'")).firstMatch.tap()
        XCTAssertTrue(app.buttons["Route starten"].waitForExistence(timeout: 5))
        foto(app, "\(n)-13-haustuer")
        app.buttons["Route starten"].tap()
        sleep(1)
        foto(app, "\(n)-14-laufroute")
        let naechstes = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Nächstes Haus'")).firstMatch
        XCTAssertTrue(naechstes.waitForExistence(timeout: 5))
        naechstes.tap()
        sleep(1)
        foto(app, "\(n)-15-tuer-zaehlen")
        app.buttons["Davon aufgemacht mehr"].firstMatch.tap()
        app.buttons["Davon aufgemacht mehr"].firstMatch.tap()
        app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Weiter zu Tür'")).firstMatch.tap()
        sleep(1)
        foto(app, "\(n)-16-tuer-ergebnis")
        app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Gespräch'")).firstMatch.tap()
        sleep(1)
        foto(app, "\(n)-17-tuer-frage")
    }

    /// jede Rolle meldet sich an und sieht Heute
    func testJedeRolleKommtRein() {
        for k in ["tom", "mehmet", "jana", "lea", "sven", "kai"] {
            let app = starten("SYSTEM")
            anmelden(app, k)
            if app.buttons["Weiter"].waitForExistence(timeout: 3) { app.buttons["Weiter"].tap() }
            XCTAssertTrue(app.buttons["Plakat setzen"].waitForExistence(timeout: 10), "\(k) kommt nicht auf Heute")
            if k == "lea" {
                reiter(app, "Mehr")
                let wahlkreis = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Heute im Wahlkreis'")).firstMatch
                XCTAssertTrue(wahlkreis.waitForExistence(timeout: 5))
                wahlkreis.tap()
                sleep(2)
                foto(app, "lea-wahlkreis")
            }
            if k == "tom" {
                reiter(app, "Karte")
                sleep(2)
                foto(app, "tom-karte-ohne-plakatdienst")
            }
            app.terminate()
        }
    }
}
