package de.roterfuchs.wahlkampf.anliegen

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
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

    /** H3: wer kommt für dieses Anliegen in Frage */
    @GetMapping("/api/anliegen/{id}/stellen")
    fun stellen(@PathVariable id: UUID): List<Zustaendig> {
        val a = s.finde(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        val abteilung = konten.gliederung(s.gliederung(id))
        val kreis = abteilung?.parentId?.let { konten.gliederung(it) }
        val bezirk = kreis?.name?.removePrefix("Kreis ") ?: "Bezirk"
        return listOfNotNull(
            abteilung?.let { Zustaendig(Stelle.ABTEILUNG, it.name, "Abteilung") },
            Zustaendig(Stelle.KANDIDIERENDE, "Kandidierende im Wahlkreis", "Wahlkreis $bezirk"),
            Zustaendig(Stelle.FRAKTION, "Fraktion", "BVV $bezirk"),
            Zustaendig(Stelle.FACHREFERAT, "Fachreferat Parteivorstand", fachreferate[a.thema] ?: "Allgemeines"),
        )
    }

    @PostMapping("/api/anliegen/{id}/weiterleiten")
    fun weiterleiten(@PathVariable id: UUID, @RequestBody an: Zustaendig) =
        s.weiterleiten(id, an)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.CONFLICT, "schon beantwortet")

    // TODO Berechtigung
    @PatchMapping("/api/anliegen/{id}/status")
    fun status(@PathVariable id: UUID, @RequestBody neu: StatusAenderung) =
        s.status(id, neu)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    /** H4: Statusseite für die Person, nur mit dem Link aus der Nachricht */
    @GetMapping("/api/oeffentlich/anliegen/{token}")
    fun status(@PathVariable token: String) = s.perToken(token)?.copy(id = UUID(0, 0), token = null)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @DeleteMapping("/api/oeffentlich/anliegen/{token}/kontakt")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun kontaktLoeschen(@PathVariable token: String) {
        if (!s.kontaktLoeschen(token)) throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    companion object {
        val fachreferate = mapOf(
            "Wohnen" to "Wohnen und Bauen",
            "Bus und Bahn" to "Mobilität",
            "Kita und Schule" to "Bildung",
            "Sicherheit" to "Innen und Recht",
            "Sauberkeit" to "Umwelt",
        )
    }
}
