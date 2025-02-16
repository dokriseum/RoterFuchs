package de.roterfuchs.wahlkampf.konto

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.security.SecureRandom
import java.sql.Timestamp
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

data class Einladung(val token: String, val link: String, val gueltigBis: Instant, val antrag: String)

data class EinladungInfo(val gliederung: String, val gueltig: Boolean)

@Service
class Einladungen(
    private val jdbc: JdbcClient,
    private val konten: Konten,
    @Value("\${wahlkampf.web-url}") private val web: String,
    @Value("\${wahlkampf.einladung.antrag-url}") private val antrag: String,
) {
    private val zufall = SecureRandom()

    fun erstellen(gliederung: UUID, von: UUID, gueltig: Duration = Duration.ofDays(7)): Einladung {
        val b = ByteArray(12).also { zufall.nextBytes(it) }
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(b)
        val bis = Instant.now().plus(gueltig)
        jdbc.sql("insert into konto.einladung (token, gliederung_id, von, gueltig_bis) values (:t, :g, :v, :b)")
            .param("t", token)
            .param("g", gliederung)
            .param("v", von)
            .param("b", Timestamp.from(bis))
            .update()
        return Einladung(token, "$web/einladung/$token", bis, antrag)
    }

    fun info(token: String): EinladungInfo? = jdbc.sql(
        """
        select g.name, e.gueltig_bis > now() and e.angenommen_am is null
          from konto.einladung e join konto.gliederung g on g.id = e.gliederung_id
         where e.token = :t
        """
    )
        .param("t", token)
        .query { rs, _ -> EinladungInfo(rs.getString(1), rs.getBoolean(2)) }
        .optional()
        .orElse(null)

    /** nach der Registrierung: Unterstützerrolle in der Gliederung */
    fun annehmen(token: String, person: UUID): Boolean {
        val g = jdbc.sql(
            "update konto.einladung set angenommen_am = now() where token = :t and angenommen_am is null and gueltig_bis > now() returning gliederung_id"
        )
            .param("t", token)
            .query(UUID::class.java)
            .optional()
            .orElse(null) ?: return false
        konten.rolleGeben(person, g, Rolle.UNTERSTUETZER)
        return true
    }
}

@RestController
class EinladungController(private val einladungen: Einladungen, private val konten: Konten) {

    @PostMapping("/api/einladungen")
    @ResponseStatus(HttpStatus.CREATED)
    fun erstellen(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): Einladung {
        if (!konten.hatRolle(jwt.personId(), gliederung, Rolle.MITGLIED, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        return einladungen.erstellen(gliederung, jwt.personId())
    }

    @GetMapping("/api/oeffentlich/einladungen/{token}")
    fun info(@PathVariable token: String) = einladungen.info(token) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @PostMapping("/api/einladungen/{token}/annehmen")
    fun annehmen(@AuthenticationPrincipal jwt: Jwt, @PathVariable token: String) {
        konten.anmelden(jwt)
        if (!einladungen.annehmen(token, jwt.personId())) throw ResponseStatusException(HttpStatus.GONE)
    }
}
