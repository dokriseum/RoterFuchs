# Wahlkampf-App

App für den Straßenwahlkampf einer Abteilung: Aktionen und Schichten,
Plakate auf der Karte, Haustürgespräche, Infostände mit Strichliste,
Anliegen von Bürgern, Visitenkarten und Standortbewertungen.

## Aufbau

- `backend/` Spring Boot 4.2 mit Kotlin, Spring Modulith, PostgreSQL mit PostGIS.
  Jedes Modul (aktion, plakat, haustuer, anliegen, ...) hat ein eigenes Schema.
- `android/` Jetpack Compose, ein Gradle-Modul pro Bereich unter `feature/`,
  Daten und Offline-Speicher in `core/data`, Farben und Bausteine in `core/design`.
- `ios/` SwiftUI, gleiche Bereiche wie Android. Netz, Offline-Speicher und
  Abgleich in `Wahlkampf/Daten`, Karten mit MapKit.
- `keycloak/` Realm mit Testkonten, wird beim Start importiert.

Die Oberfläche hält sich an den Figma-Entwurf, hell und dunkel. Umschalten geht
unter Mehr, Standard ist wie das System.

## Lokal starten

Gebraucht wird JDK 25, Docker und ein Android Studio, das AGP 9.5 kann.

Passwörter stehen nicht im Repository. Vorher `.env.example` nach `.env` kopieren
und jede Zeile mit einem eigenen Wert füllen, `.env` bleibt lokal:

```sh
cp .env.example .env
docker compose up -d
cd backend
set -a; . ../.env; set +a
./gradlew bootRun --args='--spring.profiles.active=demo'
```

Das Profil `demo` spielt die Testdaten aus `db/demo` ein. Ohne Profil ist die
Datenbank leer.

Keycloak läuft auf http://localhost:8180, Admin-Konsole mit `KC_ADMIN` und
`KC_ADMIN_PASSWORT` aus der `.env`. Datenbank und Keycloak hören nur auf
127.0.0.1.

Die App spricht `localhost:8080` (Backend) und `localhost:8180` (Keycloak) an.
Auf dem Emulator oder Handy also vorher:

```sh
adb reverse tcp:8080 tcp:8080
adb reverse tcp:8180 tcp:8180
```

Dann in `android/`:

```sh
./gradlew :app:installProdDebug
```

## iOS

Gebraucht wird ein Mac mit Xcode 26 und [XcodeGen](https://github.com/yonaskolb/XcodeGen).
Das Xcode-Projekt steht nicht im Repository, es entsteht aus `ios/project.yml`:

```sh
brew install xcodegen
cd ios
xcodegen generate
open Wahlkampf.xcodeproj
```

Es gibt zwei Ziele mit demselben Code. „Wahlkampf“ ist die echte App,
„Wahlkampf Demo“ hat eine eigene Bundle-ID (`de.roterfuchs.wahlkampf.dev`), ein
Icon mit DEMO-Band und auf der Anmeldeseite den Knopf „Offline-Demo ohne
Server“ mit denselben Testkonten wie Android. Den Demo-Code (`ios/Demo` und
`ios/Umgebung/Demo`) kompiliert nur das Demo-Ziel. Für „Wahlkampf“ liefert
`ios/Umgebung/Prod` an derselben Stelle `nil`.

Backend und Keycloak stehen in der `Info.plist` als `API_URL` und `ISSUER`,
gesetzt in `project.yml`. Die Demo spricht `localhost` an, das erreicht im
Simulator direkt den Mac. Die echte App braucht dort https-Adressen.

Anmeldung läuft über `ASWebAuthenticationSession` mit PKCE, die Tokens liegen
im Schlüsselbund (nur dieses Gerät, ab der ersten Entsperrung). Die
Offline-Daten liegen in Application Support mit Dateischutz, nicht im Backup.

`.github/workflows/ios.yml` läuft bei Änderungen unter `ios/`: Unit-Tests,
UI-Tests im Simulator mit Bildschirmfotos hell und dunkel (Artefakt
`ios-ergebnisse`), danach ein Release-Build von „Wahlkampf“, der nach
Demo-Klassen durchsucht wird.

## Testkonten

Passwort ist bei allen fünf `TESTKONTO_PASSWORT` aus der `.env`, mindestens 12
Zeichen. Keycloak liest es beim ersten Import des Realms, danach steht es in
Keycloak selbst.

| Konto  | Rolle                                                       |
|--------|-------------------------------------------------------------|
| helga  | Koordination im Kreis Lichtenberg                           |
| mehmet | Mitglied in Friedrichsfelde/Rummelsburg                     |
| jana   | Kampagnenleitung Landesverband                              |
| lea    | Mitglied in Karlshorst, kandidiert im Wahlkreis Lichtenberg |
| tom    | Unterstützer ohne Parteibuch                                |

Ohne Konto kann man sich auf der Startseite über „Ohne Konto mitmachen“ für
öffentliche Termine eintragen.

## Offline-Demo ohne Server

Die App gibt es in zwei Varianten. `prod` ist die echte App. `dev` heißt auf dem
Handy „Wahlkampf Dev“, lässt sich neben `prod` installieren und hat auf der
Anmeldeseite zusätzlich den Knopf „Offline-Demo ohne Server“.

```sh
cd android
./gradlew :app:installDevDebug
```

Über den Knopf meldet man sich ohne Passwort mit einem Testkonto an. Backend und
Keycloak braucht es dafür nicht, die Antworten kommen aus `DemoServer` im
Speicher der App. Nach einem Neustart der App ist alles wieder wie am Anfang.
Nur die Kartenkacheln von OpenFreeMap laden weiter aus dem Netz.

| Konto         | Rolle                                        | Was man sieht                                   |
|---------------|----------------------------------------------|-------------------------------------------------|
| Tom Becker    | Unterstützer                                 | nur öffentliche Aktionen, Plakate               |
| Mehmet Yılmaz | Mitglied                                     | alle Aktionen der Abteilung, Spontanaktion      |
| Helga Meier   | Koordination im Kreis                        | dazu Anliegen und Warnungen zu Standorten       |
| Jana Krüger   | Kampagnenleitung Landesverband               | wie Helga, für ganz Berlin                      |
| Lea Schulz    | Mitglied Karlshorst, Kandidierende Wahlkreis | „Heute im Wahlkreis“                            |
| Sven Wolff    | Gebietsverwaltung                            | wie Gast, darf im Backend Stimmbezirke einspielen |
| Kai Lorenz    | Administration                               | wie Gast, darf im Backend Stimmbezirke einspielen |
| Gast          | ohne Konto                                   | öffentliche Termine, Eintragen ohne Konto       |

Der Demo-Code liegt nur in `app/src/dev`. In `app/src/prod` steht an derselben
Stelle `Umgebung.demo()`, das `null` zurückgibt, deshalb wird für `prod` keine
einzige Demo-Klasse kompiliert. Das prüfen `OhneDemoTest` (`testProdDebugUnitTest`)
und in der CI ein Schritt, der die prod-APK nach `de/roterfuchs/wahlkampf/demo`
durchsucht.

## Sicherheit

Rechte prüft jeder Controller über `Konten.pruefen`. Eine Rolle gilt in ihrer
Gliederung und allem darunter. Die Gruppen stehen in `Rolle.kt`: `AKTIVE`
(ab Unterstützer), `MITGLIEDER`, `LEITUNG` (Koordination, Kampagnenleitung) und
`GEBIETE`. Was jemand nicht sehen darf, beantwortet das Backend mit 404, damit
sich fremde IDs nicht durchprobieren lassen. `RechteTest` fragt jede Regel
einmal über HTTP an.

- Tokens müssen von Keycloak kommen und `wahlkampf-api` als Audience haben.
- Konto löschen in der App löscht auch das Keycloak-Konto, über den Client
  `wahlkampf-backend` (`KEYCLOAK_URL`, `KEYCLOAK_BACKEND_SECRET`). Fehlt das,
  bleibt das Keycloak-Konto stehen und das Backend schreibt eine Warnung.
- Alles unter `/api/oeffentlich` ist je IP gedrosselt: 60 Anfragen pro Minute,
  5 Anmeldungen pro 10 Minuten. Hinter einem Reverse Proxy
  `server.forward-headers-strategy=native` setzen, sonst teilen sich alle eine IP.
- Gäste können sich nur für öffentliche, kommende Schichten eintragen. Der
  Bestätigungslink geht per Mail, wenn `spring.mail.*` und `MAIL_VON` gesetzt
  sind. Sonst steht er nur im Profil `demo` im Log.
- Die App speichert Anmeldung und Visitenkarte mit einem Schlüssel aus dem
  Android Keystore, die Datenbank mit SQLCipher. Backup und Umzug aufs neue
  Handy sind aus.
- Klartext-HTTP gibt es nur im Debug-Build für `localhost`. Ein Release-Build
  braucht https-Adressen:
  `./gradlew :app:assembleProdRelease -PapiUrl=https://... -Pissuer=https://.../realms/wahlkampf`

## Tests

Backend, braucht Docker wegen Testcontainers:

```sh
cd backend
./gradlew test
```

`ModuleTest` prüft, dass die Module nur über erlaubte Wege aufeinander zugreifen,
und schreibt die Doku nach `build/spring-modulith-docs`.

Android hat Screenshot-Tests mit Paparazzi, die Bilder liegen unter
`src/test/snapshots` im jeweiligen Modul:

```sh
cd android
./gradlew verifyPaparazziDebug
# nach Änderungen an der Oberfläche
./gradlew recordPaparazziDebug
```

## Release

`.github/workflows/release.yml` baut bei jedem Push auf `master` ein
Vorab-Release `v0.2.<Lauf>` mit prod-APK, Demo-APK (`-demo.apk`, die dev-Variante)
und Backend-Jar, vorher laufen alle Tests. Dazu kommt
`-ios-demo-simulator.zip`, die iOS-Demo für den Simulator. Auf ein echtes iPhone
lässt sie sich ohne Signatur nicht spielen. Im Simulator geht es so:

```sh
unzip wahlkampf-*-ios-demo-simulator.zip
open -a Simulator
xcrun simctl install booted "Wahlkampf Demo.app"
xcrun simctl launch booted de.roterfuchs.wahlkampf.dev
```
Wer eine feste Version will, pusht einen Tag:

```sh
git tag v1.0.0
git push origin v1.0.0
```

Ohne Keystore ist die prod-APK nur ein Debug-Build. Für eine signierte Release-APK unter
Settings → Secrets → Actions anlegen: `KEYSTORE_BASE64` (`base64 -w0 release.jks`),
`KEYSTORE_PASSWORT`, `KEY_ALIAS` und `KEY_PASSWORT`.

## Was noch fehlt

Der Testbericht aus Sicht der Nutzenden steht in [docs/testbericht-servicequalitaet.md](docs/testbericht-servicequalitaet.md), mit allen Befunden und wie man den Prüflauf wiederholt.

- Englisch nur für Tabs, Anmeldung und Mehr. Der Rest steht fest im Code.
- iOS ist bisher nur im Simulator getestet. Signieren, TestFlight und Push über
  APNs fehlen, Nachrichten holt die App per Hintergrundabruf.
- Sperrzonen für Plakate (PLA-06), Fotos bei Plakaten und Nachbereitung.
- Bei abgesagten Serien und Nachrückern von der Warteliste bekommt niemand Bescheid.
- Gäste-Links gehen per Mail raus, wenn `MAIL_VON` und `SPRING_MAIL_HOST` gesetzt sind.
  Sonst stehen sie nur im Debug-Log des Profils `demo`. SMS fehlt.

Alles Weitere steht als `TODO` im Code.

## Versionen

Stand Dezember 2026: Kotlin 2.5.0, Spring Boot 4.2.0, Spring Modulith 2.2.0,
Gradle 9.9.4, JDK 25, AGP 9.5.3, compileSdk und targetSdk 37, Compose BOM 2026.12.00,
Ktor 3.6.2, Room 2.8.5, MapLibre 13.8.0, Keycloak 26.8.3, PostgreSQL 18 mit PostGIS 3.7.
iOS: Swift 6, Xcode 26, ab iOS 18.

Der alte Stand mit den Versionen von 2024 liegt unter dem Tag `v0.1.0`.

Wer schon mit PostgreSQL 17 gestartet hat: Ab 18 liegt das Volume eine Ebene höher.
Die alten Demodaten einmal wegwerfen und neu anlegen:

```sh
docker compose down -v
docker compose up -d
```

Die Karte in der Android-App kommt von OpenFreeMap, Kartendaten
© OpenStreetMap-Mitwirkende. Die iOS-App nimmt die Karten von Apple.
