package de.roterfuchs.wahlkampf.plakat

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@RestController
class PlakatExport(private val repo: PlakatRepository, private val konten: Konten, private val uebersicht: PlakatUebersicht) {

    private val datum = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Berlin"))

    @GetMapping("/api/plakate/uebersicht")
    fun uebersicht(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): Uebersicht {
        konten.pruefen(jwt.personId(), gliederung, *PlakatController.DUERFEN)
        return uebersicht.fuer(gliederung)
    }

    /** PLA-09: Nachweis fürs Ordnungsamt. Semikolon und Komma als Dezimaltrenner, damit Excel es direkt öffnet */
    @GetMapping("/api/plakate/export.csv")
    fun csv(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): ResponseEntity<String> {
        val zeilen = plakate(jwt, gliederung).map { p ->
            listOf(
                p.nummer.toString(),
                "%.6f".format(Locale.GERMANY, p.lat),
                "%.6f".format(Locale.GERMANY, p.lon),
                p.format.name,
                p.traeger.name,
                p.status.name,
                datum.format(p.gesetztAm),
                datum.format(p.statusAm),
            ).joinToString(";")
        }
        val text = "﻿" + (listOf("Nr;Breite;Länge;Format;Befestigung;Status;Gesetzt;Letzte Änderung") + zeilen).joinToString("\r\n")
        return datei(text, "plakate.csv", MediaType("text", "csv", Charsets.UTF_8))
    }

    @GetMapping("/api/plakate/export.geojson")
    fun geojson(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): ResponseEntity<Map<String, Any>> {
        val fc = mapOf(
            "type" to "FeatureCollection",
            "features" to plakate(jwt, gliederung).map { p ->
                mapOf(
                    "type" to "Feature",
                    "geometry" to mapOf("type" to "Point", "coordinates" to listOf(p.lon, p.lat)),
                    "properties" to mapOf(
                        "nr" to p.nummer,
                        "format" to p.format,
                        "befestigung" to p.traeger,
                        "status" to p.status,
                        "gesetzt" to p.gesetztAm,
                    ),
                )
            },
        )
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("plakate.geojson").build().toString())
            .contentType(MediaType.parseMediaType("application/geo+json"))
            .body(fc)
    }

    private fun plakate(jwt: Jwt, gliederung: UUID): List<Plakat> {
        // Standorte aller Plakate gehen nur an die, die mit dem Ordnungsamt zu tun haben
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
        return repo.inGliederungen(konten.gliederungenMitUnterbau(listOf(gliederung)), null, null, null)
            .filter { it.status != PlakatStatus.ABGEHAENGT }
    }

    private fun datei(text: String, name: String, typ: MediaType) = ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
        .contentType(typ)
        .body(text)
}
