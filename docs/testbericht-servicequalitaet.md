# Testbericht: Servicequalität aus Sicht der Nutzenden

Geprüft am 16. Dezember 2026, Stand `master` ab Commit `cc56600`. iOS 0.2.0 „Wahlkampf Demo“
im Simulator, Android 0.2.x Variante `dev` über die Paparazzi-Bilder, beide mit der
Offline-Demo und ihren Testkonten.

## Kurzfassung

Die Abläufe für die Straße tragen: Plakat setzen, Spontanaktion, Haustür mit Zählen je Haus,
Schichten an- und abmelden. Sie sind kurz, erklären sich selbst und halten sich an die
Datensparsamkeit, die der Anforderungskatalog verlangt. Plakat setzen braucht 4 Tipps, die
Spontanaktion 4 Tipps in genau 3 Schritten, an der Tür wird nur gezählt.

Für einen Einsatz mit echten Menschen reicht der Stand noch nicht. Zwei Befunde sind kritisch.

- Die Einwilligung für Rückfragen bietet Arabisch, Russisch und Ukrainisch an. Gezeigt und
  gespeichert wird dann der deutsche Text mit der falschen Sprachkennung (B-01).
- Koordination kann in keiner der beiden Apps eine Aktion anlegen. Auf Android ist der Knopf
  da und tut nichts, auf iOS fehlt er (B-02).

Dazu kommen schwere Mängel. Fehler im Netz erscheinen als leere Liste, auf Android gibt es zwei
Erinnerungsschalter, hinter denen nichts steckt, und der Kontrast im hellen Modus reicht nicht
für Sonnenlicht. Bei 200 % Schrift werden die Anmeldeknöpfe abgeschnitten.

| Dimension | Frage aus Sicht der Nutzenden | Urteil |
|---|---|---|
| Zuverlässigkeit | Tut die App, was sie anzeigt? | mit Mängeln: Attrappen, Fehler als Leerzustand (B-03, B-04, B-12) |
| Reaktionsfähigkeit | Wie schnell bin ich fertig, erfahre ich rechtzeitig davon? | gut beim Erfassen, schwach bei Benachrichtigungen (B-15) |
| Vertrauen | Weiß ich, was mit meinen Daten passiert? | gut, außer bei der Einwilligung in fremden Sprachen (B-01) |
| Einfühlung | Passt die App zu meiner Rolle und meinen Fähigkeiten? | mit Mängeln: Koordination fehlt (B-02, B-07), Schrift und Kontrast (B-05, B-06) |
| Gestaltung | Ist die Oberfläche ruhig, einheitlich und lesbar? | gut, hell und dunkel stimmig, kleine Abweichungen zwischen den Plattformen (B-13) |

## Was geprüft wurde und was nicht

Geprüft wurde der Prototyp so, wie ihn Genossen ohne Server vorgeführt bekommen: die
Offline-Demo mit den Testkonten Helga (Koordination), Mehmet (Mitglied), Lea (Kandidatin),
Tom (Unterstützer) und dem Gast ohne Konto.

| Plattform | Umgebung | Wie geprüft |
|---|---|---|
| iOS | Xcode 26.6, Simulator iPhone 17 Pro, iOS 26.5, CI auf `macos-26` | UI-Tests mit Zeitmessung, Barrierefreiheits-Audit von Xcode auf 20 Bildschirmen hell und dunkel, Lauf mit Schriftgröße AX2 (etwa 200 %), Bildschirmfotos |
| Android | Paparazzi-Bilder (37 Bildschirme), Quellcode | Sichtprüfung der Bilder, Durchgang der Abläufe im Code |
| beide | Anforderungskatalog, UX/UI-Playbook von uxpeak | Abgleich aller Anforderungen, die Nutzende sehen oder bemerken |

Nicht geprüft und deshalb ohne Urteil:

- Echte Testpersonen. Der Katalog verlangt Tests mit lautem Denken, ein Drittel über 60,
  draußen bei Sonne, Regen und mit Handschuhen. Das ersetzt dieser Bericht nicht.
- Ein echtes Gerät. Alle Zeiten stammen aus dem Simulator auf einem Mac. Kaltstart auf einem
  vier Jahre alten Mittelklassegerät (PER-03) ist nicht gemessen.
- VoiceOver und TalkBack mit echter Bedienung. Der Audit von Xcode findet fehlende
  Beschriftungen, er ersetzt keinen Durchgang mit Screenreader. Auf Android lief gar keine
  Prüfung der Barrierefreiheit.
- Android im Betrieb. Paparazzi zeichnet Bildschirme ohne Karte (die graue Fläche ist
  MapLibre) und ohne Interaktion.
- Anmeldung über Keycloak und das Mitgliedernetz, Mail für Gäste, Abgleich mit einem echten
  Server.

## Vorgehen

Servicequalität heißt hier: Bekommt die Person ihre Aufgabe erledigt, schnell genug, ohne
Überraschung und mit Vertrauen in die App. Die fünf Dimensionen oben sind an SERVQUAL angelehnt
und auf eine App übertragen. Je Bildschirm kamen die Prüffragen der Dialogprinzipien aus
ISO 9241-110 dazu: Passt der Ablauf zur Aufgabe? Sagt der Bildschirm, wo ich bin und was als
Nächstes kommt? Kann ich Fehler zurücknehmen? Reagiert die App, wie ich es erwarte?

Für jede Arbeitspersona aus dem Katalog wurde ihr „Job“ als Aufgabe durchgespielt. Wo es ging,
hat ein UI-Test die Aufgabe ausgeführt, gemessen und fotografiert (`ios/UITests/PruefungTests.swift`).

Schweregrade der Befunde:

| Grad | Bedeutung |
|---|---|
| 4 kritisch | Aufgabe scheitert oder es entsteht ein rechtliches Risiko. Vor jedem Einsatz beheben. |
| 3 schwer | Aufgabe gelingt nur mit Umweg, oder Nutzende verlassen sich auf etwas, das nicht passiert. |
| 2 mittel | Kostet Zeit oder Vertrauen, die Aufgabe gelingt trotzdem. |
| 1 gering | Schönheitsfehler. |

## Die Aufgaben der Personas

### Mehmet will um 22 Uhr spontan plakatieren

Mehmet tippt auf „Spontanaktion“, wählt „Plakatieren“, bestätigt den Ort mit „Hier“ und startet
mit „Aktion starten“. Das sind 4 Tipps in den 3 Schritten, die AKT-07 vorgibt. Der Ort kommt aus
dem Standort, die Adresse steht darunter („Leopoldstraße 18“ im Test), Schieben der Karte
verschiebt ihn. Startzeit „Jetzt“ ist vorgewählt.

Gemessen wurden 20,9 s ab „Heute“. Davon wartet der Test 6 s fest auf Karte und Antwort. Die
eigentliche Bedienung liegt also bei etwa 15 s, inklusive Wartezeit auf den Standort.

Gut: Nach 21 Uhr sagt die App vorher, dass wegen der Ruhezeit nur wenige Personen den Hinweis
bekommen, und nennt die Zahl (Android-Bild „spontanWann“). Mehmet weiß damit, woran er ist.

Schwach: Ob jemand mitkommt, erfährt Mehmet erst, wenn andere die App öffnen. Es gibt keine
Push-Nachricht (B-15). Ob irgendwo noch Plakate fehlen, zeigt die Karte nicht: Sie kennt nur
gesetzte Plakate, keine Lücken oder Soll-Standorte.

Plakat setzen: 4 Tipps („Plakat setzen“, „Plakat hier setzen“, „Position passt“, „Plakat
speichern“), danach „Gespeichert. Das Plakat ist für deine Abteilung sichtbar.“ Der Test brauchte
12,2 s ab „Heute“ bei vorgeladener Karte. Das Ziel von PER-05 (unter 10 s vom Entsperren bis zum
Speichern) liegt in Reichweite, denn ein Mensch tippt schneller als XCUITest, der vor jedem Tipp
auf das Element wartet. Nachgewiesen ist es nicht. Motiv, Format und Träger sind
vorausgewählt, wer nichts ändern will, tippt nur durch. Ungenaues GPS meldet die App mit
„GPS ungenau (± 86 m), Nadel prüfen“.

### Helga will sehen, wer kommt und wer den Pavillon mitbringt

Helga sieht bei jedem Infostand die Schichten mit „2 von 3“ und seit dem letzten Stand unter
„Wer bringt was?“ den Gegenstand (Pavillon, Klapptisch). Sie sieht nicht, wer kommt: Die Schicht
zeigt nur die Zahl, keine Namen (B-07). Ihr Job aus dem Katalog („ohne zehnmal anzurufen“) ist
damit halb erledigt.

Eine neue Aktion kann Helga nicht anlegen (B-02). Auf Android steht oben „Neue Aktion“, der Knopf
reagiert nicht. Auf iOS fehlt er. Bleibt nur die Spontanaktion, die für geplante Termine mit
Schichten, Treffpunkt und Material nicht gedacht ist. AKT-01 ist eine Muss-Anforderung.

Die Genehmigung des Standplatzes steht mit Behörde, Aktenzeichen und Frist in der Aktion
(INF-02). Die Nachbereitung schlägt Zahlen aus Anmeldungen und Strichliste vor und sagt das
auch („Vorschlag aus Anmeldungen und Strichliste. Bitte prüfen.“).

### Tom will einmal mithelfen, ohne Mitglied zu werden

Als Gast ohne Konto sieht Tom die öffentlichen Aktionen, wählt eine aus, gibt Vorname und
Kontaktweg an, stimmt zu und tippt „Anmelden“. Die App sagt danach ehrlich, dass er erst über
den Link in der Nachricht angemeldet ist. „Leichte Sprache“ ist ein Schalter ganz oben und ändert
alle Texte des Formulars (BF-04).

Im Simulator dauerte das 51,5 Sekunden mit 8 Tipps, dazu das Tippen von Vorname und Kontakt.

Gefunden hat der Prüflauf dabei B-03. Fehlt das Netz, zeigt die Liste „Gerade nichts geplant“.
Tom glaubt dann, es gäbe nichts zu tun, und geht. In der Demo-App passiert genau das, wenn man auf
der Startseite „Ohne Konto mitmachen“ tippt statt den Gast im Blatt der Testkonten zu wählen,
denn dieser Weg fragt den echten Server.

### Lea will wissen, wo sie heute dazustoßen kann

„Heute im Wahlkreis“ zeigt eine Karte mit allen Aktionen des Tages und darunter die Liste mit
„ab 10 Uhr · 3 Personen“ und „Dazustoßen“ (INF-06). Der Hinweis „Interne Treffpunkte sehen nur
Mitglieder“ erklärt, warum manche Orte fehlen. Das klappt ohne Befund.

### Jana will eine Kampagne in einer Stunde ausrollen

Das geht in der App nicht und ist auch nicht ihr Ort: Der Katalog sieht dafür eine
Web-Oberfläche vor (PLT-02, Soll), die es noch nicht gibt. In der App sieht Jana wie Helga die
Aktionen, Anliegen und Warnungen, aber keine Auswertung, wo die Kampagne ankommt.

### Die Menschen an der Tür und am Stand

Sie nutzen die App nicht, sind aber betroffen. An der Tür zählt die App Haushalte, geöffnete
Türen und je Tür das Ergebnis, ohne Namen und Wohnung. Der Bildschirm sagt das in einem Satz.
Ein Anliegen speichert nur den Stimmbezirk. Rückruf gibt es nur mit Einwilligung, Text und Uhrzeit
werden gespeichert (RUE-03).

Genau hier liegt B-01: Wer Arabisch, Russisch oder Ukrainisch wählt, bekommt den deutschen Text
vorgelegt. Die Person stimmt etwas zu, das sie vielleicht nicht lesen kann, und der gespeicherte
Nachweis behauptet eine andere Sprache.

## Messwerte

| Ablauf | Tipps | Zeit im Simulator | Anmerkung |
|---|---|---|---|
| Plakat setzen (PER-05) | 4 | 12,2 s | ab „Heute“, Karte vorgeladen. Ziel unter 10 s nicht nachgewiesen |
| Spontanaktion (AKT-07) | 4 in 3 Schritten | 20,9 s | davon 6 s feste Wartezeit im Test |
| Gast ohne Konto (AKT-04) | 8, dazu Vorname und Kontakt tippen | 51,5 s | über den Demo-Gast, mit Leichter Sprache. Endet mit „Danke! Wir haben dir eine Nachricht geschickt.“ |
| Anliegen mit Einwilligung (RUE-03) | nicht gemessen | nicht gemessen | Test kam nicht bis zur Einwilligung: die Tastatur verdeckt den Schalter, siehe B-18 |
| Haustür: erste Tür mit Gespräch | 6 ab „Heute“ | nicht gemessen | Haushalte sind vorbelegt, „Davon aufgemacht“ mit Stepper |

Die Zeiten sind Obergrenzen für die Bedienung: XCUITest wartet vor jedem Tipp, bis das Element
da ist. Sie sagen nichts über ein älteres Gerät.

## Barrierefreiheit

### Audit von Xcode

Der Audit (`performAccessibilityAudit`) lief auf denselben 20 Bildschirmen einmal hell, einmal
dunkel und auf 5 Bildschirmen mit großer Schrift.

| Art | hell | dunkel | Schrift AX2 |
|---|---|---|---|
| Kontrast | 121 | 28 | nicht geprüft |
| Text abgeschnitten | 31 | 30 | 9 |
| Schriftgröße passt sich nicht vollständig an | 28 | 28 | nicht geprüft |
| Zielgröße zu klein | 9 | 9 | nicht geprüft |
| Text nicht erreichbar | 1 | 1 | nicht geprüft |
| zusammen | 190 | 96 | 9 |

Der Unterschied zwischen hell und dunkel steckt fast ganz im Kontrast. Von den 121 Treffern im
hellen Modus betreffen 75 Elemente ohne Beschriftung, meist Symbole und Trennlinien, der Rest
Nebentexte, Marken und Knöpfe.

„Text abgeschnitten“ meldet der Audit auch bei normaler Schrift auf der Anmeldeseite für alle
Knöpfe. Auf den Bildschirmfotos ist dort nichts abgeschnitten. Diese Meldungen gelten deshalb als
unsicher, bis jemand sie auf einem Gerät nachsieht. Bei 200 % ist das Abschneiden dagegen auf
dem Foto zu sehen (B-06).

Die vollständigen Listen mit Bildschirm, Art und Element liegen nach jedem Lauf im Artefakt
`ios-ergebnisse` als `befund-hell.txt`, `befund-dunkel.txt` und `befund-gross.txt`.

### Kontrast nachgerechnet

Kontrastverhältnis nach WCAG 2.2, gefordert sind 4,5:1 für normalen Text und 3:1 für großen
Text und Bedienelemente (BF-01).

| Vordergrund auf Hintergrund | Verhältnis | Wo | Urteil |
|---|---|---|---|
| Weiß auf Rot `#E2000F` | 4,95:1 | Hauptknöpfe | erfüllt |
| Rot auf Weiß | 4,95:1 | Textknöpfe, Symbole | erfüllt |
| Rot auf Grau `#F2F2F7` | 4,44:1 | „Haus überspringen“, Links auf grauem Grund | knapp verfehlt |
| Nebentext (secondaryLabel) auf Weiß | 3,44:1 | Untertitel aller Zeilen | verfehlt |
| Grün `#34C759` auf Weiß | 2,22:1 | Marke „öffentlich“, „live fürs Team“ | verfehlt |
| Blau `#007AFF` auf Weiß | 4,02:1 | Marke „angemeldet“, 11 pt | verfehlt |
| Rot auf Dunkelgrau `#1C1C1E` | 3,44:1 | rote Texte im dunklen Modus | verfehlt |
| Nebentext dunkel auf `#1C1C1E` | 5,94:1 | Untertitel im dunklen Modus | erfüllt |

Draußen in der Sonne zählt das mehr als am Schreibtisch (BF-03). Der helle Modus ist der, den die
meisten draußen nutzen.

### Schrift bei etwa 200 %

Mit der Systemgröße AX2 (Fließtext 33 statt 17 pt) bleiben „Heute“, „Aktionen“ und die
Kartenleiste lesbar. Die Kacheln brechen sauber um, die Legende der Karte auch.

Abgeschnitten werden:

- auf der Anmeldeseite alle drei grauen und roten Knöpfe: „Mit Mitgliedernetz a…“,
  „Mit Passkey anm…“, „Offline-Demo oh…“. Wer die Schrift groß gestellt hat, kann nicht lesen,
  womit er sich anmeldet.
- an der Tür der Hinweis „0, wenn niemand da war“. Er rutscht unter die Knopfleiste.
- auf „Heute“ die letzte Zeile von „Flyer U-Bhf. Tierpark“ hinter der Tableiste.
  Das löst sich beim Scrollen.

Die Beschriftungen der Tableiste wachsen nicht mit. Das ist Verhalten des Systems.

## Befundliste

Sortiert nach Schweregrad. „A“ heißt Android, „i“ heißt iOS.

| ID | Grad | Wo | Anforderung | Befund | Folge für Nutzende | Vorschlag |
|---|---|---|---|---|---|---|
| B-01 | 4 | A, i | RUE-03, BF-05 | Einwilligung: Arabisch, Russisch und Ukrainisch sind wählbar, angezeigt und gespeichert wird der deutsche Text mit der gewählten Sprachkennung (`AnliegenScreen.kt`, `AnliegenAnsicht.swift`) | Person stimmt einem Text zu, den sie nicht lesen kann. Nachweis ist falsch. | Nur Sprachen anbieten, für die ein geprüfter Text da ist. Übersetzungen beauftragen. |
| B-02 | 4 | A, i | AKT-01 | Koordination kann keine Aktion anlegen. Android: „Neue Aktion“ ohne Funktion (`WahlkampfApp.kt`, `neu = { }`). iOS: kein Knopf. | Helga plant weiter per Telefon und Zettel. Kern des Katalogs fehlt. | Formular für Aktionen mit Schichten, Treffpunkt, Material und Sichtbarkeit bauen. |
| B-03 | 3 | A, i | AKT-04 | Gastliste zeigt bei Netzfehler „Gerade nichts geplant“. Fehler wird verschluckt (`runCatching … getOrDefault`, `try? … ?? []`). | Gast glaubt, es gibt nichts, und geht. | Fehler als Hinweis mit „Nochmal versuchen“ zeigen, wie in den anderen Listen. |
| B-04 | 3 | A | PLA-07, AKT-08 | „Erinnerung am Vortag“ und „Erinnerung täglich 18 Uhr“ sind Schalter ohne Wirkung. iOS plant beide wirklich. | Wer sich auf die Erinnerung verlässt, verpasst Schicht oder Abhängfrist. | Mit WorkManager und Benachrichtigung anbinden oder bis dahin ausblenden. |
| B-05 | 3 | A, i | BF-01, BF-03 | Kontrast verfehlt bei Nebentext (3,44:1), grünen und blauen Marken (2,22:1 und 4,02:1), roten Texten im dunklen Modus (3,44:1). | In der Sonne schlecht lesbar, besonders für Ältere. | Nebentext dunkler (mindestens 4,5:1), Marken mit dunklerem Grün und Blau, Rot im dunklen Modus aufhellen. |
| B-06 | 3 | i | BF-02 | Bei 200 % Schrift sind die Anmeldeknöpfe und ein Hinweis an der Tür abgeschnitten. | Wer große Schrift braucht, kommt schon an der Anmeldung nicht weiter. | Knopftexte umbrechen lassen statt kürzen. Auf Android mit `fontScale = 2f` nachprüfen. |
| B-07 | 3 | A, i | AKT-03, Persona Helga | Schichten zeigen nur „2 von 3“. Wer kommt, sieht auch die Koordination nicht. | Helga muss weiter herumtelefonieren. | Für Koordination die Vornamen je Schicht zeigen, für alle anderen weiter nur die Zahl. |
| B-08 | 3 | A, i | PER-01 | Kartenkacheln kommen aus dem Netz (OpenFreeMap auf Android, Apple auf iOS). Offline bleibt die Karte leer. | Beim Plakatieren im Funkloch keine Orientierung. | Kacheln des Gebiets vorab laden (PMTiles), wie im Katalog unter „Karten“ vorgesehen. |
| B-15 | 3 | A, i | BEN-04, AKT-08 | Keine Push-Nachrichten. iOS holt Nachrichten per Hintergrundabruf, wann das System will. | Spontanaktion um 22 Uhr erreicht Mitglieder zu spät oder gar nicht. | APNs und FCM ohne Inhalte in der Nachricht anbinden. |
| B-09 | 2 | i | PER-04 | Plakatkarte auf iOS ohne Clustering. Android clustert. | Mit 120 Plakaten unauffällig, bei 10.000 unübersichtlich und langsam. | MapKit mit `MKMapView` und Clustering oder MapLibre wie auf Android. |
| B-10 | 2 | A, i | SEC-03 | „Sicherheitslücke melden · Quellcode · Datenschutz · Lizenzen“ ist reiner Text, nichts lässt sich antippen. | Wer eine Lücke melden will, findet keinen Weg. Datenschutzerklärung nicht erreichbar. | Vier echte Links. |
| B-11 | 2 | A | BF-05 | Englische Oberfläche halb übersetzt: „Appearance“ mit „Hell“ und „Dunkel“, „Mitglied · switch“. | Wirkt unfertig, Englisch Sprechende raten. | Alle Texte in `strings.xml` übernehmen. |
| B-12 | 2 | A | PLA-02, PLA-06 | „Foto hinzufügen (optional)“ und „Sperrzonen pflegen“ sehen antippbar aus und tun nichts. | Man tippt, nichts passiert, man zweifelt an der App. | Ausblenden, bis es die Funktion gibt. |
| B-16 | 2 | A, i | AKT-10 | Kalender: nur der einzelne Termin, kein abonnierbarer Feed in der App, obwohl das Backend ihn hat. | Wer alle Schichten im Kalender will, trägt jede einzeln ein. | Unter „Angemeldet“ den Feed-Link zum Abonnieren anbieten. |
| B-13 | 1 | i | Playbook | Thema beim Anliegen ist auf iOS ein Aufklappmenü, auf Android eine Reihe Chips. | Ein Tipp mehr, Optionen verdeckt, Geräte verhalten sich unterschiedlich. | Wie Android als Auswahl direkt zeigen. |
| B-14 | 1 | i | BF-03 | Zielgrößen: Audit meldet 9 zu kleine Ziele, darunter „Deutsch · English“ auf der Startseite und die Zähler an der Tür. Die Stepper sind 44 pt, das Minimum von Apple. | Mit Handschuhen schwer zu treffen. | An der Tür 56 pt, Sprachwahl als Zeile mit voller Höhe. |
| B-17 | 1 | i | AKT-04 | In der Demo-App führt „Ohne Konto mitmachen“ auf der Startseite ins echte Netz, der Demo-Gast sitzt im Blatt der Testkonten. | Bei Vorführungen erscheint eine leere Liste (siehe B-03). | Im Demo-Ziel den Knopf auf den Demo-Gast umleiten. |
| B-18 | 1 | i | RUE-03 | Anliegen: Das Textfeld ist mehrzeilig, die Eingabetaste macht eine neue Zeile. Über der Tastatur gibt es kein „Fertig“. Solange die Tastatur offen ist, liegt der Schalter „Person will über den Stand informiert werden“ unter ihr. Schließen geht nur durch Ziehen der Liste. Der automatische Test hat in drei Läufen keinen sicheren Weg gefunden, die Tastatur zu schließen. | An der Haustür, Klemmbrett in der anderen Hand, sucht man den Schalter. | Über der Tastatur „Fertig“ einblenden (`ToolbarItemGroup(placement: .keyboard)`) und das Feld per `@FocusState` schließen. |

## Abgleich mit den Anforderungen, die Nutzende bemerken

Nur Muss-Anforderungen und die Soll-Anforderungen, die man in der App sieht. Backend, Betrieb und
Prozesse fehlen hier.

| ID | Kurz | Stand |
|---|---|---|
| AKT-01 | Aktionen anlegen | fehlt (B-02) |
| AKT-02 | Sichtbarkeit intern, parteiweit, öffentlich | erfüllt, als Marke an jeder Aktion |
| AKT-03 | An- und abmelden mit einem Tipp, Warteliste | erfüllt |
| AKT-04 | Externe ohne Konto, Double-Opt-in, Löschen nach 30 Tagen | erfüllt, Löschen per nächtlichem Job im Backend. Fehleranzeige mangelhaft (B-03) |
| AKT-05 | Schichten | erfüllt |
| AKT-06 | Wer bringt was | teilweise: Ausleihe ja, Namen nein |
| AKT-07 | Spontanaktion in 3 Schritten | erfüllt, gemessen |
| AKT-08 | Benachrichtigung mit Opt-in und Ruhezeit | teilweise: Einstellungen und Hinweis ja, Zustellung ohne Push (B-15) |
| AKT-10 | Kalender, Feed | teilweise (B-16) |
| PLA-01 | Plakat mit einem Tipp am Standort, Position ziehen | erfüllt, mit 4 Tipps inklusive Angaben |
| PLA-02 | Motiv, Format, Träger, Foto | teilweise: Foto fehlt, auf Android als Attrappe (B-12) |
| PLA-03 | Status ändern | erfüllt |
| PLA-04 | Karte mit Filtern | erfüllt |
| PLA-07 | Abhängfrist, Erinnerung, Route | teilweise: Erinnerung auf Android ohne Wirkung (B-04) |
| PLA-08 | Export GeoJSON und CSV | erfüllt, nur für Leitung |
| TZT-05 | Status je Haus, Fragebogen, nächste Tür | erfüllt |
| TZT-06 | Leitfaden offline | erfüllt, mit Marke „ohne Netz verfügbar“ |
| TZT-07 | Komplett offline, Sync ohne Datenverlust | erfüllt für Einträge, Karte fehlt (B-08) |
| INF-01 | Infostand mit Schichten, Material, Standplatz | erfüllt |
| INF-02 | Genehmigung je Standplatz | teilweise: Behörde, Aktenzeichen, Frist ja, PDF-Anhang und Erinnerung vor Fristablauf nicht gesehen |
| INF-05 | Strichliste | erfüllt, erscheint nur während der Stand läuft |
| NET-01 | Visitenkarte, Felder einzeln freigeben | erfüllt |
| NET-02 | QR mit vCard 4.0 | erfüllt |
| NET-03 | Gegenseitiger Austausch in der App | fehlt |
| NET-05 | Kontaktliste nur lokal | erfüllt, der Bildschirm sagt es |
| ORT-01, ORT-02 | Standorte bewerten mit Gründen | erfüllt |
| RUE-01, RUE-02 | Anliegen anonym mit Stimmbezirk | erfüllt |
| RUE-03 | Einwilligung | mangelhaft (B-01) |
| RUE-04 | Weiterleiten | erfüllt |
| BEN-02 | Passkey | Knopf vorhanden, ohne Server nicht prüfbar |
| BEN-04 | Push fein einstellbar | teilweise (B-15) |
| BEN-05 | Konto löschen mit Export | erfüllt, iOS warnt beim Abmelden vor offenen Einträgen |
| PER-02 | Konflikte sichtbar | erfüllt: Karte mit „Meiner gilt“ und „So lassen“ |
| PER-05 | Plakat in unter 10 s | nicht nachgewiesen (12,2 s im Testroboter) |
| BF-01 | WCAG 2.2 AA | verfehlt beim Kontrast (B-05) |
| BF-02 | Screenreader, 200 % Schrift | teilweise (B-06), Android ungeprüft |
| BF-03 | Sonne, Handschuhe, einhändig | teilweise: Hauptknöpfe unten im Daumenbereich, Kontrast und Zielgrößen knapp (B-05, B-14) |
| BF-04 | Leichte Sprache für Externe | erfüllt im Gast-Formular |
| BF-05 | Deutsch, Englisch, Einwilligung in 5 Sprachen | teilweise (B-01, B-11) |
| DS-06 | Standort nur bei aktiver Nutzung | erfüllt, der Dialog kommt erst beim Öffnen der Karte |

## Was gut funktioniert

Jeder Bildschirm hat genau einen roten Hauptknopf, unten im Daumenbereich. Nebenaktionen sind grau
oder roter Text. Das hält die Bildschirme ruhig, hell wie dunkel, und folgt dem Playbook.

Die App erklärt an den Stellen, wo Misstrauen entstehen könnte, in einem Satz, was sie speichert:
an der Tür, beim Anliegen, bei den Kontakten, beim Standort und im Konto („Standortverlauf: nie“).
Das ist für eine Partei-App nach dem Fall CDU connect der wichtigste Beitrag zur Servicequalität.

Offline ist sichtbar statt versteckt. „Ohne Netz und Abgleich“ zeigt, was wartet. Ein Konflikt
wird mit beiden Ständen und Uhrzeit erklärt, Nutzende entscheiden mit einem Tipp.

Rollen sind sauber getrennt. Tom sieht nur Öffentliches, Lea den Wahlkreis, Warnungen zu Orten
sieht nur die Koordination und nur zusammengefasst. Die UI-Tests melden sich mit allen
Testkonten an.

## Reihenfolge für die nächsten Arbeiten

1. B-01 und B-02 vor jeder Vorführung mit echten Personen beheben.
2. B-03, B-04 und B-12 zusammen angehen: Alles, was die App anzeigt, muss auch passieren.
3. B-05 und B-06 im Designsystem lösen, dann gelten die Farben auf allen Bildschirmen.
4. B-08 und B-15 brauchen Server und Betrieb und gehören in die Planung für den Pilot.
5. Danach der Test mit echten Personen, den der Katalog verlangt. Erst der zeigt, ob die
   85 % erfolgreiche Erstnutzung erreichbar sind.

## Prüflauf wiederholen

Der Prüflauf steckt in `ios/UITests/PruefungTests.swift` und läuft bei jeder Änderung unter `ios/`
im Workflow „iOS“ mit. Einzelne Tests startet man unter Actions → iOS → „Run workflow“ mit dem
Feld „nur“, zum Beispiel `WahlkampfUITests/PruefungTests/testGrosseSchrift`.

Das Artefakt `ios-ergebnisse` enthält danach:

- `befund-*.txt` mit allen Meldungen des Audits
- `messung-*.txt` mit Zeiten und Tipps
- die Bildschirmfotos, darunter `gross-*.png` mit 200 % Schrift, `spontan-*.png` und `gast-*.png`
