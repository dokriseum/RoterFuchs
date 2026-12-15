package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.laengerAls
import de.roterfuchs.wahlkampf.ungueltig
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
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
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.UUID

/** [webseite] ist ein verstecktes Feld im Formular. Menschen lassen es leer, Bots füllen es aus. */
data class GastAnmeldung(
    val schichtId: UUID,
    val vorname: String,
    val kontakt: String,
    val einverstanden: Boolean,
    val webseite: String? = null,
)

/** Mail gibt es nur, wenn spring.mail und wahlkampf.mail.von gesetzt sind. SMS fehlt noch. */
@Service
class Bestaetigung(
    private val mail: ObjectProvider<JavaMailSender>,
    @Value("\${wahlkampf.web-url}") private val web: String,
    @Value("\${wahlkampf.mail.von:}") private val von: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun senden(kontakt: String, token: String) {
        val link = "$web/api/oeffentlich/bestaetigen/$token"
        val sender = mail.ifAvailable
        if (sender != null && von.isNotBlank() && '@' in kontakt) {
            sender.send(
                SimpleMailMessage().apply {
                    from = von
                    setTo(kontakt)
                    subject = "Bitte bestätige deine Anmeldung"
                    text = "Hallo,\n\nmit diesem Link bestätigst du deine Anmeldung:\n$link\n\nWenn du das nicht warst, ignoriere die Mail einfach."
                },
            )
            return
        }
        // ohne Kontakt und nur auf DEBUG, sonst landen Anmeldelinks in jedem Log-Archiv
        log.debug("Kein Versand eingerichtet, Bestätigungslink: {}", link)
    }
}

@Service
class Gaeste(private val jdbc: JdbcClient, private val bestaetigung: Bestaetigung) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val zufall = SecureRandom()

    /** null, wenn die Schicht nicht zu einer öffentlichen, kommenden Aktion gehört */
    @Transactional
    fun anmelden(a: GastAnmeldung): String? {
        val offen = jdbc.sql(
            """
            select count(*) from aktion.schicht s join aktion.aktion a on a.id = s.aktion_id
            where s.id = :s and a.sichtbarkeit = 'OEFFENTLICH' and s.ende > now()
            """
        )
            .param("s", a.schichtId)
            .query(Int::class.java)
            .single() > 0
        if (!offen) return null
        val kontakt = a.kontakt.trim().lowercase()
        // dieselbe Adresse mehrfach anmelden bringt nichts, verschickt aber Nachrichten an Fremde
        val hier = jdbc.sql("select count(*) from aktion.gast where kontakt = :k and schicht_id = :s")
            .param("k", kontakt)
            .param("s", a.schichtId)
            .query(Int::class.java)
            .single()
        val unbestaetigt = jdbc.sql("select count(*) from aktion.gast where kontakt = :k and bestaetigt_am is null")
            .param("k", kontakt)
            .query(Int::class.java)
            .single()
        if (hier > 0 || unbestaetigt >= MAX_OFFEN) return ""
        val voll = jdbc.sql("select count(*) from aktion.gast where schicht_id = :s").param("s", a.schichtId).query(Int::class.java).single()
        if (voll >= MAX_JE_SCHICHT) throw ResponseStatusException(HttpStatus.CONFLICT, "Schicht ist voll")
        val token = ByteArray(24).also { zufall.nextBytes(it) }.let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }
        jdbc.sql("insert into aktion.gast (schicht_id, vorname, kontakt, token) values (:s, :v, :k, :t)")
            .param("s", a.schichtId)
            .param("v", a.vorname.trim())
            .param("k", kontakt)
            .param("t", token)
            .update()
        bestaetigung.senden(kontakt, token)
        return token
    }

    fun bestaetigen(token: String): Boolean = token.length in 20..64 && jdbc.sql(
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
            .map { it.oeffentlich() }
    }

    @GetMapping("/api/oeffentlich/aktionen/{id}")
    fun eine(@PathVariable id: UUID): Aktion {
        val a = repo.finde(id)
        if (a == null || a.sichtbarkeit != Sichtbarkeit.OEFFENTLICH) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return a.oeffentlich()
    }

    @PostMapping("/api/oeffentlich/anmeldung")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun anmelden(@RequestBody a: GastAnmeldung) {
        if (!a.webseite.isNullOrBlank()) return
        if (!a.einverstanden) ungueltig("Einwilligung fehlt")
        if (a.vorname.isBlank() || a.vorname.laengerAls(60)) ungueltig("Vorname fehlt oder ist zu lang")
        if (a.kontakt.trim().length < 5 || a.kontakt.laengerAls(120)) ungueltig("Kontakt ungültig")
        // Antwort immer gleich, damit niemand ausprobieren kann, wer schon angemeldet ist
        gaeste.anmelden(a) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    @GetMapping("/api/oeffentlich/bestaetigen/{token}", produces = ["text/plain;charset=UTF-8"])
    fun bestaetigen(@PathVariable token: String): String =
        if (gaeste.bestaetigen(token)) "Danke, du bist angemeldet." else "Link ungültig oder schon benutzt."
}

/** ohne Ansprechperson und ohne die eigene Anmeldung, die gibt es ohne Konto ja nicht */
private fun Aktion.oeffentlich() = copy(ansprechpersonId = null)

private const val MAX_OFFEN = 3
private const val MAX_JE_SCHICHT = 50
