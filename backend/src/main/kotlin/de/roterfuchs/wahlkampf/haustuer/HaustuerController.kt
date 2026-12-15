package de.roterfuchs.wahlkampf.haustuer

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/haustuer")
class HaustuerController(private val h: Haustueren, private val konten: Konten) {

    @GetMapping("/kampagnen")
    fun kampagnen(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): List<Kampagne> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.AKTIVE)
        return kampagnenFuer(gliederung)
    }

    /** eigene Gliederung und alles darüber */
    private fun kampagnenFuer(gliederung: UUID): List<Kampagne> {
        val oben = generateSequence(konten.gliederung(gliederung)) { g -> g.parentId?.let { konten.gliederung(it) } }.map { it.id }.toList()
        return h.kampagnen(oben, gliederung)
    }

    @GetMapping("/kampagnen/{id}/routen")
    fun routen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestParam gliederung: UUID): List<RouteKurz> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.AKTIVE)
        return h.routen(id, gliederung)
    }

    @GetMapping("/routen/{id}")
    fun route(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Route {
        laufen(jwt, id)
        return h.route(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    @PostMapping("/tueren/{id}/besuch")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun besuch(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody b: Besuch) {
        laufen(jwt, h.routeDerTuer(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND))
        if (!b.stimmt()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Haushalte, geöffnet und Türen passen nicht zusammen")
        h.besuchen(id, b, jwt.personId())
    }

    /** Ist ein Team eingeteilt, laufen nur die (und die Koordination). Ohne Team alle aus der Gliederung. */
    private fun laufen(jwt: Jwt, route: UUID) {
        val p = jwt.personId()
        val (gliederung, team) = h.zuordnung(route) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        konten.pruefen(p, gliederung, *Rolle.AKTIVE)
        if (team.isNotEmpty() && p !in team && !konten.hatRolle(p, gliederung, *Rolle.LEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Route ist einem Team zugeteilt")
        }
    }

    @GetMapping("/kampagnen/{id}/leitfaden")
    fun leitfaden(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Leitfaden {
        val g = h.gliederungDerKampagne(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (!konten.imBereich(jwt.personId(), g, *Rolle.AKTIVE)) throw ResponseStatusException(HttpStatus.FORBIDDEN)
        return h.leitfaden(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    @GetMapping("/kampagnen/{id}/auswertung")
    fun auswertung(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestParam gliederung: UUID): Auswertung {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
        val k = kampagnenFuer(gliederung).find { it.id == id } ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return h.auswertung(id, k.fragen, konten.gliederungenMitUnterbau(listOf(gliederung)))
    }

    @PostMapping("/kampagnen/{id}/routen")
    @ResponseStatus(HttpStatus.CREATED)
    fun routeAnlegen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody neu: NeueRoute): RouteAngelegt {
        konten.pruefen(jwt.personId(), neu.gliederungId, Rolle.KOORDINATION)
        if (kampagnenFuer(neu.gliederungId).none { it.id == id }) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (neu.name.isBlank() || neu.name.length > 80) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Name fehlt oder ist zu lang")
        teamPruefen(neu.gliederungId, neu.team)
        return h.routeAnlegen(id, neu)
    }

    @PutMapping("/routen/{id}/team")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun team(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody team: List<UUID>) {
        val (gliederung, _) = h.zuordnung(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
        teamPruefen(gliederung, team)
        h.teamSetzen(id, team.distinct())
    }

    /** nur Leute, die in der Gliederung mitmachen, sonst landen Fremde auf der Route */
    private fun teamPruefen(gliederung: UUID, team: List<UUID>) {
        if (team.size > 20) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Höchstens 20 im Team")
        if (team.any { !konten.hatRolle(it, gliederung, *Rolle.AKTIVE) }) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Nicht alle gehören zur Gliederung")
        }
    }
}
