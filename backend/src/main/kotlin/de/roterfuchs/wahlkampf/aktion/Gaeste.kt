package de.roterfuchs.wahlkampf.aktion

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

data class GastAnmeldung(val schichtId: UUID, val vorname: String, val kontakt: String, val einverstanden: Boolean)

@Service
class Gaeste(private val jdbc: JdbcClient) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun anmelden(a: GastAnmeldung): String {
        val token = UUID.randomUUID().toString().replace("-", "")
        jdbc.sql("insert into aktion.gast (schicht_id, vorname, kontakt, token) values (:s, :v, :k, :t)")
            .param("s", a.schichtId)
            .param("v", a.vorname.trim())
            .param("k", a.kontakt.trim())
            .param("t", token)
            .update()
        // TODO Mail/SMS verschicken, bis dahin steht der Link im Log
        log.info("Bestätigungslink für {}: /api/oeffentlich/bestaetigen/{}", a.kontakt, token)
        return token
    }

    fun bestaetigen(token: String): Boolean = jdbc.sql(
        "update aktion.gast set bestaetigt_am = now() where token = :t and bestaetigt_am is null"
    )
        .param("t", token)
        .update() > 0

    /** DS-05: 30 Tage nach der Aktion weg, unbestätigte schon nach zwei Tagen */
    @Scheduled(cron = "0 17 3 * * *", zone = "Europe/Berlin")
    fun aufraeumen() {
        val alt = jdbc.sql(
            """
            delete from aktion.gast g using aktion.schicht s, aktion.aktion a
            where g.schicht_id = s.id and s.aktion_id = a.id and a.ende < :grenze
            """
        )
            .param("grenze", java.sql.Timestamp.from(Instant.now().minus(30, ChronoUnit.DAYS)))
            .update()
        val unbestaetigt = jdbc.sql("delete from aktion.gast where bestaetigt_am is null and erstellt < now() - interval '48 hours'").update()
        log.info("Gäste gelöscht: {} nach Frist, {} unbestätigt", alt, unbestaetigt)
    }
}

@RestController
class OeffentlichController(private val repo: AktionRepository, private val gaeste: Gaeste) {

    @GetMapping("/api/oeffentlich/aktionen")
    fun liste(@RequestParam gliederung: UUID): List<Aktion> {
        val jetzt = Instant.now()
        return repo.inGliederungen(setOf(gliederung), jetzt, jetzt.plus(30, ChronoUnit.DAYS))
            .filter { it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH }
            .map { it.copy(ansprechpersonId = null) }
    }

    @GetMapping("/api/oeffentlich/aktionen/{id}")
    fun eine(@PathVariable id: UUID): Aktion {
        val a = repo.finde(id)
        if (a == null || a.sichtbarkeit != Sichtbarkeit.OEFFENTLICH) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return a.copy(ansprechpersonId = null)
    }

    @PostMapping("/api/oeffentlich/anmeldung")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun anmelden(@RequestBody a: GastAnmeldung) {
        if (!a.einverstanden) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Einwilligung fehlt")
        if (a.vorname.isBlank() || a.kontakt.length < 5) throw ResponseStatusException(HttpStatus.BAD_REQUEST)
        // FIXME kein Captcha, keine Begrenzung pro IP
        gaeste.anmelden(a)
    }

    @GetMapping("/api/oeffentlich/bestaetigen/{token}", produces = ["text/plain;charset=UTF-8"])
    fun bestaetigen(@PathVariable token: String): String =
        if (gaeste.bestaetigen(token)) "Danke, du bist angemeldet." else "Link ungültig oder schon benutzt."
}
