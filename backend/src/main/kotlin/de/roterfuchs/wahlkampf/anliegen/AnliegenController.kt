package de.roterfuchs.wahlkampf.anliegen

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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
class AnliegenController(private val s: AnliegenService, private val konten: Konten) {

    @PostMapping("/api/anliegen")
    @ResponseStatus(HttpStatus.CREATED)
    fun aufnehmen(@AuthenticationPrincipal jwt: Jwt, @RequestBody n: NeuesAnliegen): Anliegen {
        if (n.text.isBlank()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Text fehlt")
        return s.aufnehmen(n, jwt.personId()).copy(token = null)
    }

    @GetMapping("/api/anliegen")
    fun liste(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): List<Anliegen> {
        if (!konten.hatRolle(jwt.personId(), gliederung, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        return s.liste(konten.gliederungenMitUnterbau(listOf(gliederung))).map { it.copy(token = null) }
    }

    // TODO Berechtigung, jeder mit Konto kann jedes Anliegen lesen
    @GetMapping("/api/anliegen/{id}")
    fun eins(@PathVariable id: UUID) = s.finde(id)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    /** H4: Statusseite für die Person, nur mit dem Link aus der Nachricht */
    @GetMapping("/api/oeffentlich/anliegen/{token}")
    fun status(@PathVariable token: String) = s.perToken(token)?.copy(id = UUID(0, 0), token = null)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @DeleteMapping("/api/oeffentlich/anliegen/{token}/kontakt")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun kontaktLoeschen(@PathVariable token: String) {
        if (!s.kontaktLoeschen(token)) throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }
}
