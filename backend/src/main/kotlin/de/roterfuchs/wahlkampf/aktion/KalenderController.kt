package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

private val TEXT_CALENDAR = MediaType("text", "calendar", Charsets.UTF_8)

@RestController
class KalenderController(private val repo: AktionRepository, private val zugriff: AktionZugriff, private val jdbc: JdbcClient) {

    @GetMapping("/api/aktionen/{id}/kalender.ics")
    fun eine(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): ResponseEntity<String> {
        val a = zugriff.sichtbar(id, jwt.personId())
        return ResponseEntity.ok().contentType(TEXT_CALENDAR).body(ICal.kalender(a.titel, listOf(a)))
    }

    @PostMapping("/api/kalender/abo")
    fun abo(@AuthenticationPrincipal jwt: Jwt): Map<String, String> {
        val token = ByteArray(24).also { SecureRandom().nextBytes(it) }
            .let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }
        jdbc.sql(
            """
            insert into aktion.kalender_abo (person_id, token) values (:p, :t)
            on conflict (person_id) do update set token = excluded.token, erstellt = now()
            """
        ).param("p", jwt.personId()).param("t", token).update()
        return mapOf("pfad" to "/api/oeffentlich/kalender/$token.ics")
    }

    @GetMapping("/api/oeffentlich/kalender/{token}.ics")
    fun feed(@PathVariable token: String): ResponseEntity<String> {
        val person = jdbc.sql("select person_id from aktion.kalender_abo where token = :t")
            .param("t", token)
            .query(UUID::class.java)
            .optional()
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND) }
        return ResponseEntity.ok().contentType(TEXT_CALENDAR).body(ICal.kalender("Meine Wahlkampf-Termine", repo.vonPerson(person)))
    }
}
