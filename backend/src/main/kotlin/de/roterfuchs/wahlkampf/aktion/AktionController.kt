package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@RestController
@RequestMapping("/api/aktionen")
class AktionController(
    private val repo: AktionRepository,
    private val teilnahmen: Teilnahmen,
    private val konten: Konten,
) {

    @GetMapping
    fun liste(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam(required = false) von: Instant?,
        @RequestParam(required = false) bis: Instant?,
    ): List<Aktion> {
        val p = jwt.personId()
        val mitglied = konten.hatRolle(p, gliederung, Rolle.MITGLIED, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)
        val start = von ?: Instant.now().truncatedTo(ChronoUnit.DAYS)
        val alle = repo.inGliederungen(
            konten.gliederungenMitUnterbau(listOf(gliederung)),
            start,
            bis ?: start.plus(60, ChronoUnit.DAYS),
            p,
        )
        return if (mitglied) alle else alle.filter { it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH }
    }

    @GetMapping("/{id}")
    fun eine(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Aktion =
        repo.finde(id, jwt.personId()) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @PostMapping("/{id}/schichten/{schicht}/teilnahme")
    fun anmelden(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @PathVariable schicht: UUID): Aktion {
        teilnahmen.anmelden(schicht, jwt.personId())
        return eine(jwt, id)
    }

    @DeleteMapping("/{id}/schichten/{schicht}/teilnahme")
    fun abmelden(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @PathVariable schicht: UUID): Aktion {
        teilnahmen.abmelden(schicht, jwt.personId())
        return eine(jwt, id)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun anlegen(@AuthenticationPrincipal jwt: Jwt, @RequestBody neu: NeueAktion): Aktion {
        if (!konten.hatRolle(jwt.personId(), neu.gliederungId, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Nur Koordination darf Aktionen anlegen")
        }
        if (!neu.ende.isAfter(neu.beginn)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Ende vor Beginn")
        val id = repo.anlegen(neu, jwt.personId())
        return repo.finde(id, jwt.personId())!!
    }
}
