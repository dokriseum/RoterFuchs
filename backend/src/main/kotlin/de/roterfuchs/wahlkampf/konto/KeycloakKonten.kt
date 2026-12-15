package de.roterfuchs.wahlkampf.konto

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/**
 * Löscht das Konto auch in Keycloak, sonst kann man sich nach dem Löschen
 * einfach wieder anmelden (DS-04). Dafür gibt es den vertraulichen Client
 * wahlkampf-backend, dessen Service-Account nur manage-users darf.
 */
@Component
class KeycloakKonten(
    @Value("\${wahlkampf.keycloak.url:}") private val url: String,
    @Value("\${wahlkampf.keycloak.realm:wahlkampf}") private val realm: String,
    @Value("\${wahlkampf.keycloak.client-id:wahlkampf-backend}") private val clientId: String,
    @Value("\${wahlkampf.keycloak.client-secret:}") private val secret: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val http = RestClient.create()

    val eingerichtet get() = url.isNotBlank() && secret.isNotBlank()

    init {
        if (!eingerichtet) log.warn("wahlkampf.keycloak ist nicht eingerichtet, gelöschte Konten bleiben in Keycloak bestehen")
    }

    fun loeschen(person: UUID) {
        if (!eingerichtet) {
            log.warn("Keycloak-Konto {} muss von Hand gelöscht werden", person)
            return
        }
        try {
            http.delete()
                .uri("$url/admin/realms/{realm}/users/{id}", realm, person)
                .header("Authorization", "Bearer ${token()}")
                .retrieve()
                .toBodilessEntity()
        } catch (e: HttpClientErrorException.NotFound) {
            // schon weg, passt
        } catch (e: RestClientException) {
            log.error("Keycloak-Konto {} nicht gelöscht: {}", person, e.message)
            throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Konto konnte nicht gelöscht werden, bitte später nochmal")
        }
    }

    private fun token(): String {
        val form = LinkedMultiValueMap<String, String>().apply {
            add("grant_type", "client_credentials")
            add("client_id", clientId)
            add("client_secret", secret)
        }
        val antwort = http.post()
            .uri("$url/realms/{realm}/protocol/openid-connect/token", realm)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body<Map<String, Any>>()
        return antwort?.get("access_token") as? String ?: throw RestClientException("kein access_token")
    }
}
