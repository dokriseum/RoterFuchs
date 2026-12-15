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
    fun kampagnen(@RequestParam gliederung: UUID): List<Kampagne> {
        // eigene Gliederung und alles darüber
        val oben = generateSequence(konten.gliederung(gliederung)) { g -> g.parentId?.let { konten.gliederung(it) } }.map { it.id }.toList()
        return h.kampagnen(oben, gliederung)
    }

    @GetMapping("/kampagnen/{id}/routen")
    fun routen(@PathVariable id: UUID, @RequestParam gliederung: UUID) = h.routen(id, gliederung)

    @GetMapping("/routen/{id}")
    fun route(@PathVariable id: UUID) = h.route(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @PostMapping("/tueren/{id}/besuch")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun besuch(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody b: Besuch) {
        if (!b.stimmt()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Haushalte, geöffnet und Türen passen nicht zusammen")
        h.besuchen(id, b, jwt.personId())
    }

    @GetMapping("/kampagnen/{id}/leitfaden")
    fun leitfaden(@PathVariable id: UUID) = h.leitfaden(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @GetMapping("/kampagnen/{id}/auswertung")
    fun auswertung(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestParam gliederung: UUID): Auswertung {
        if (!konten.hatRolle(jwt.personId(), gliederung, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        val k = kampagnen(gliederung).find { it.id == id } ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return h.auswertung(id, k.fragen, konten.gliederungenMitUnterbau(listOf(gliederung)))
    }

    @PostMapping("/kampagnen/{id}/routen")
    @ResponseStatus(HttpStatus.CREATED)
    fun routeAnlegen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody neu: NeueRoute): RouteAngelegt {
        if (!konten.hatRolle(jwt.personId(), neu.gliederungId, Rolle.KOORDINATION)) throw ResponseStatusException(HttpStatus.FORBIDDEN)
        return h.routeAnlegen(id, neu)
    }

    // FIXME prüft nicht, ob die Route zur eigenen Gliederung gehört
    @PutMapping("/routen/{id}/team")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun team(@PathVariable id: UUID, @RequestBody team: List<UUID>) = h.teamSetzen(id, team)
}
