package de.roterfuchs.wahlkampf.konto

import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class MeController(private val konten: Konten, private val daten: KontoDaten) {

    @GetMapping("/api/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): Map<String, Any?> {
        konten.anmelden(jwt)
        return mapOf(
            "id" to jwt.personId(),
            "name" to jwt.getClaimAsString("name"),
            "rollen" to konten.rollen(jwt.personId()).map {
                mapOf(
                    "gliederungId" to it.gliederung.id,
                    "gliederung" to it.gliederung.name,
                    "typ" to it.gliederung.typ,
                    "rolle" to it.rolle,
                )
            },
        )
    }

    @GetMapping("/api/me/export")
    fun export(@AuthenticationPrincipal jwt: Jwt) = daten.export(jwt.personId())

    @DeleteMapping("/api/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun loeschen(@AuthenticationPrincipal jwt: Jwt) = daten.loeschen(jwt.personId())
}
