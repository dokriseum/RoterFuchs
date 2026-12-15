package de.roterfuchs.wahlkampf.benachrichtigung

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

// Echtes Push (FCM/APNs) kommt später, bis dahin fragt die App alle 15 Minuten nach
@RestController
class BenachrichtigungController(private val b: Benachrichtigungen, private val konten: Konten) {

    @GetMapping("/api/nachrichten")
    fun neue(@AuthenticationPrincipal jwt: Jwt) = b.neue(jwt.personId())

    @PostMapping("/api/nachrichten/{id}/gelesen")
    fun gelesen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID) = b.gelesen(jwt.personId(), id)

    @GetMapping("/api/einstellungen/benachrichtigung")
    fun einstellung(@AuthenticationPrincipal jwt: Jwt) = b.einstellung(jwt.personId())

    @PutMapping("/api/einstellungen/benachrichtigung")
    fun speichern(@AuthenticationPrincipal jwt: Jwt, @RequestBody e: Einstellung) = b.speichern(jwt.personId(), e)

    @GetMapping("/api/benachrichtigung/reichweite")
    fun reichweite(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam lat: Double,
        @RequestParam lon: Double,
    ): Reichweite {
        // dieselben, die eine Spontanaktion starten dürfen. Sonst lässt sich abfragen, wie viele wo wohnen.
        konten.pruefen(jwt.personId(), gliederung, *Rolle.MITGLIEDER)
        return b.reichweite(gliederung, lat, lon)
    }
}
