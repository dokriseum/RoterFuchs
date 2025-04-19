# Wahlkampf-App

App für den Straßenwahlkampf einer Abteilung: Aktionen und Schichten,
Plakate auf der Karte, Haustürgespräche, Infostände mit Strichliste,
Anliegen von Bürgern, Visitenkarten und Standortbewertungen.

## Aufbau

- `backend/` Spring Boot 3.4 mit Kotlin, Spring Modulith, PostgreSQL mit PostGIS.
  Jedes Modul (aktion, plakat, haustuer, anliegen, ...) hat ein eigenes Schema.
- `android/` Jetpack Compose, ein Gradle-Modul pro Bereich unter `feature/`,
  Daten und Offline-Speicher in `core/data`, Farben und Bausteine in `core/design`.
- `keycloak/` Realm mit Testkonten, wird beim Start importiert.

Die Oberfläche hält sich an den Figma-Entwurf, hell und dunkel. Umschalten geht
unter Mehr, Standard ist wie das System.

## Lokal starten

Gebraucht wird JDK 21, Docker und Android Studio Ladybug (oder neuer).

```sh
docker compose up -d
cd backend
./gradlew bootRun --args='--spring.profiles.active=demo'
```

Das Profil `demo` spielt die Testdaten aus `db/demo` ein. Ohne Profil ist die
Datenbank leer.

Keycloak läuft auf http://localhost:8180, Admin-Konsole mit admin/admin.

Die App spricht `localhost:8080` (Backend) und `localhost:8180` (Keycloak) an.
Auf dem Emulator oder Handy also vorher:

```sh
adb reverse tcp:8080 tcp:8080
adb reverse tcp:8180 tcp:8180
```

Dann in `android/`:

```sh
./gradlew :app:installDebug
```

## Testkonten

Passwort ist überall `test`.

| Konto  | Rolle                                                       |
|--------|-------------------------------------------------------------|
| helga  | Koordination im Kreis Lichtenberg                           |
| mehmet | Mitglied in Friedrichsfelde/Rummelsburg                     |
| jana   | Kampagnenleitung Landesverband                              |
| lea    | Mitglied in Karlshorst, kandidiert im Wahlkreis Lichtenberg |
| tom    | Unterstützer ohne Parteibuch                                |

Ohne Konto kann man sich auf der Startseite über „Ohne Konto mitmachen“ für
öffentliche Termine eintragen.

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

Ein Tag mit `v` vorne startet `.github/workflows/release.yml`:

```sh
git tag v0.2.0
git push origin v0.2.0
```

Der Workflow lässt die Tests laufen und hängt APK und Backend-Jar an ein
GitHub-Release. Tags mit `v0.` werden als Vorabversion markiert.

Ohne Keystore gibt es nur eine Debug-APK. Für eine signierte Release-APK unter
Settings → Secrets → Actions anlegen: `KEYSTORE_BASE64` (`base64 -w0 release.jks`),
`KEYSTORE_PASSWORT`, `KEY_ALIAS` und `KEY_PASSWORT`.

## Was noch fehlt

- iOS gibt es nicht.
- Englisch nur für Tabs, Anmeldung und Mehr. Der Rest steht fest im Code.
- Sperrzonen für Plakate (PLA-06), Fotos bei Plakaten und Nachbereitung.
- Bei abgesagten Serien und Nachrückern von der Warteliste bekommt niemand Bescheid.
- Gäste-Links werden nur ins Log geschrieben, Mail und SMS fehlen.

Alles Weitere steht als `TODO` im Code.

## Versionen

Stand Dezember 2024: Kotlin 2.1.0, Spring Boot 3.4.1, Spring Modulith 1.3.1,
AGP 8.7.3, Compose BOM 2024.12.01, Ktor 3.0.3, MapLibre 11.7.1, Keycloak 26.0.7,
PostgreSQL 17 mit PostGIS 3.5.

Die Karte kommt von OpenFreeMap, Kartendaten © OpenStreetMap-Mitwirkende.
