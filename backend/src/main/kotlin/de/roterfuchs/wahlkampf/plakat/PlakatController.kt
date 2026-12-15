package de.roterfuchs.wahlkampf.plakat

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/plakate")
class PlakatController(private val repo: PlakatRepository, private val konten: Konten, private val abhaengen: Abhaengen) {


    @GetMapping("/motive")
    fun motive() = repo.motive()

    @GetMapping
    fun liste(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam(required = false) status: Set<PlakatStatus>?,
        @RequestParam(required = false) motiv: UUID?,
        @RequestParam(required = false) gesetztVor: Instant?,
    ): List<Plakat> {
        pruefen(jwt, gliederung)
        return repo.inGliederungen(konten.gliederungenMitUnterbau(listOf(gliederung)), status, motiv, gesetztVor)
    }

    @GetMapping("/abhaengen")
    fun abhaengen(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam lat: Double,
        @RequestParam lon: Double,
    ): AbhaengRoute {
        pruefen(jwt, gliederung)
        return abhaengen.route(konten.gliederungenMitUnterbau(listOf(gliederung)), lat, lon)
    }

    @GetMapping("/{id}")
    fun eins(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Plakat {
        val p = repo.finde(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        pruefen(jwt, p.gliederungId)
        return p.copy(gesetztVonName = p.gesetztVon?.let { konten.anzeigename(it) })
    }

    @PostMapping
    fun setzen(@AuthenticationPrincipal jwt: Jwt, @RequestBody p: NeuesPlakat): Plakat {
        pruefen(jwt, p.gliederungId)
        if (!koordinate(p.lat, p.lon)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Koordinate ungültig")
        return repo.setzen(p, jwt.personId())
    }

    @PutMapping("/{id}/status")
    fun status(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID,
        @RequestBody aenderung: StatusAenderung,
        @RequestParam(defaultValue = "false") erzwingen: Boolean,
    ): ResponseEntity<Plakat> {
        val p = repo.finde(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        pruefen(jwt, p.gliederungId)
        return when (val e = repo.status(id, aenderung, jwt.personId(), erzwingen)) {
            is StatusErgebnis.Gespeichert -> ResponseEntity.ok(e.plakat)
            is StatusErgebnis.Konflikt -> ResponseEntity.status(HttpStatus.CONFLICT).body(e.aktuell)
        }
    }

    data class Position(val lat: Double, val lon: Double)

    @PutMapping("/{id}/position")
    fun verschieben(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody pos: Position): Plakat {
        val p = repo.finde(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        pruefen(jwt, p.gliederungId)
        if (!koordinate(pos.lat, pos.lon)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Koordinate ungültig")
        repo.verschieben(id, pos.lat, pos.lon)
        return repo.finde(id)!!
    }

    private fun pruefen(jwt: Jwt, gliederung: UUID) {
        konten.pruefen(jwt.personId(), gliederung, *DUERFEN)
    }

    private fun koordinate(lat: Double, lon: Double) = lat in -90.0..90.0 && lon in -180.0..180.0

    companion object {
        val DUERFEN = arrayOf(Rolle.MITGLIED, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG, Rolle.UNTERSTUETZER)
    }
}
