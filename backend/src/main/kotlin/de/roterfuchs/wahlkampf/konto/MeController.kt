package de.roterfuchs.wahlkampf.konto

import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class MeController {

    @GetMapping("/api/me")
    fun me(@AuthenticationPrincipal jwt: Jwt) = mapOf(
        "id" to jwt.subject,
        "name" to jwt.getClaimAsString("name"),
    )
}
