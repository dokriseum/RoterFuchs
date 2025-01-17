package de.roterfuchs.wahlkampf.gebiet

import com.fasterxml.jackson.databind.JsonNode
import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/gebiete")
class GebietController(private val gebiete: Gebiete, private val konten: Konten) {

    @GetMapping(produces = ["application/geo+json", "application/json"])
    fun liste(
        @RequestParam art: GebietsArt,
        @RequestParam(required = false) gliederung: UUID?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) stichtag: LocalDate?,
    ) = gebiete.alsFeatureCollection(gebiete.gueltig(art, stichtag ?: LocalDate.now(), gliederung))

    @PostMapping("/import")
    fun importieren(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam art: GebietsArt,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) ab: LocalDate,
        @RequestParam(required = false) quelle: String?,
        @RequestParam(defaultValue = "schluessel") schluesselFeld: String,
        @RequestParam(defaultValue = "name") nameFeld: String,
        @RequestBody geojson: JsonNode,
    ): ImportErgebnis {
        if (!konten.hatRolle(jwt.personId(), gliederung, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        if (geojson.path("type").asText() != "FeatureCollection") {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "FeatureCollection erwartet")
        }
        val zuordnen = if (art == GebietsArt.STIMMBEZIRK || art == GebietsArt.WAHLKREIS) null else gliederung
        return gebiete.importieren(geojson, art, ab, quelle, schluesselFeld, nameFeld, zuordnen)
    }

    @GetMapping("/differenz")
    fun differenz(
        @RequestParam art: GebietsArt,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) alt: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) neu: LocalDate,
    ) = gebiete.differenz(art, alt, neu).filter { it.aenderung != Aenderung.GLEICH }

    @GetMapping("/{id}/verschneidung")
    fun verschneidung(@PathVariable id: UUID, @RequestParam mit: GebietsArt) = gebiete.verschneidung(id, mit)

    @PostMapping("/adressen/import")
    fun adressen(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID, @RequestBody geojson: JsonNode): ImportErgebnis {
        if (!konten.hatRolle(jwt.personId(), gliederung, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        return gebiete.adressenImportieren(geojson)
    }
}
