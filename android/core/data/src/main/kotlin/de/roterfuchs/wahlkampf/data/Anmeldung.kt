package de.roterfuchs.wahlkampf.data

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class Anmeldung(private val sitzung: Sitzung) {

    suspend fun intent(passkey: Boolean = false): Intent {
        val konfig = konfiguration()
        val anfrage = AuthorizationRequest.Builder(
            konfig,
            BuildConfig.CLIENT_ID,
            ResponseTypeValues.CODE,
            Uri.parse("de.roterfuchs.wahlkampf:/oauth2redirect"),
        )
            .setScope("openid profile email offline_access")
            .apply {
                // Keycloak zeigt dann direkt die Passkey-Abfrage, wenn im Realm eingerichtet
                if (passkey) setAdditionalParameters(mapOf("acr_values" to "passkey"))
            }
            .build()
        return sitzung.authService.getAuthorizationRequestIntent(anfrage)
    }

    suspend fun abschliessen(daten: Intent) {
        val antwort = AuthorizationResponse.fromIntent(daten)
        val fehler = AuthorizationException.fromIntent(daten)
        if (antwort == null) throw fehler ?: IllegalStateException("Anmeldung abgebrochen")

        val state = AuthState(antwort, fehler)
        val tokenAntwort = suspendCancellableCoroutine { k ->
            sitzung.authService.performTokenRequest(antwort.createTokenExchangeRequest()) { r, ex ->
                if (r != null) k.resume(r) else k.resumeWithException(ex ?: IllegalStateException())
            }
        }
        state.update(tokenAntwort, null)
        sitzung.speichern(state)
    }

    private suspend fun konfiguration(): AuthorizationServiceConfiguration = suspendCancellableCoroutine { k ->
        AuthorizationServiceConfiguration.fetchFromIssuer(Uri.parse(BuildConfig.ISSUER), { konfig, ex ->
            if (konfig != null) k.resume(konfig) else k.resumeWithException(ex ?: IllegalStateException())
        }, HttpVerbindung)
    }
}
