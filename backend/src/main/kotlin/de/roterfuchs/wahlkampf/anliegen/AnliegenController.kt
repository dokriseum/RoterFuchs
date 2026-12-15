package de.roterfuchs.wahlkampf.anliegen

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import de.roterfuchs.wahlkampf.laengerAls
import de.roterfuchs.wahlkampf.ungueltig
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
        konten.pruefen(jwt.personId(), n.gliederungId, *Rolle.AKTIVE)
        if (n.text.isBlank()) ungueltig("Text fehlt")
        if (n.text.laengerAls(4000) || n.thema.laengerAls(60) || n.quelle.laengerAls(30)) ungueltig("Text zu lang")
        n.kontakt?.let { k ->
            if (k.vorname.isBlank() || k.vorname.laengerAls(60) || k.kontakt.trim().length < 5 || k.kontakt.laengerAls(120)) {
                ungueltig("Kontakt ungültig")
            }
            if (k.weg.laengerAls(10) || k.sprache.laengerAls(5) || k.einwilligungText.laengerAls(1000)) ungueltig("Kontakt ungültig")
        }
        return s.aufnehmen(n, jwt.personId()).copy(token = null)
    }

    @GetMapping("/api/anliegen")
    fun liste(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): List<Anliegen> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
        return s.liste(konten.gliederungenMitUnterbau(listOf(gliederung))).map { it.copy(token = null) }
    }

    /** lesen darf die Koordination und wer es selbst aufgenommen hat */
    @GetMapping("/api/anliegen/{id}")
    fun eins(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Anliegen {
        lesbar(jwt, id)
        return s.finde(id)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    private fun lesbar(jwt: Jwt, id: UUID) {
        val (gliederung, von) = s.herkunft(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (von != jwt.personId()) konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
    }

    private fun bearbeitbar(jwt: Jwt, id: UUID) {
        val (gliederung, _) = s.herkunft(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
    }

    /** H3: wer kommt für dieses Anliegen in Frage */
    @GetMapping("/api/anliegen/{id}/stellen")
    fun stellen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): List<Zustaendig> {
        bearbeitbar(jwt, id)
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
    fun weiterleiten(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody an: Zustaendig): Anliegen {
        bearbeitbar(jwt, id)
        if (an.name.laengerAls(120) || an.beschreibung.laengerAls(200)) ungueltig("Text zu lang")
        return s.weiterleiten(id, an)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.CONFLICT, "schon beantwortet")
    }

    @PatchMapping("/api/anliegen/{id}/status")
    fun status(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody neu: StatusAenderung): Anliegen {
        bearbeitbar(jwt, id)
        if (neu.text.laengerAls(2000)) ungueltig("Text zu lang")
        return s.status(id, neu)?.copy(token = null) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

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
