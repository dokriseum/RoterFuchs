package de.roterfuchs.wahlkampf.data

import android.content.Context
import de.roterfuchs.wahlkampf.data.lokal.SicherePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Hält den AuthState von AppAuth, verschlüsselt mit einem Keystore-Schlüssel (SEC-04) */
class Sitzung(context: Context) {

    private val prefs = SicherePrefs(context, "sitzung")
    private val dienst = AuthorizationService(
        context,
        AppAuthConfiguration.Builder().setConnectionBuilder(verbindung).build(),
    )

    var state: AuthState = prefs.getString("auth")?.let { runCatching { AuthState.jsonDeserialize(it) }.getOrNull() } ?: AuthState()
        private set

    private val _angemeldet = MutableStateFlow(state.isAuthorized)
    val angemeldet: StateFlow<Boolean> = _angemeldet.asStateFlow()

    var gliederungId: String?
        get() = prefs.getString("gliederung")
        set(value) = prefs.putString("gliederung", value)

    fun speichern(neu: AuthState) {
        state = neu
        prefs.putString("auth", neu.jsonSerializeString())
        _angemeldet.value = neu.isAuthorized
    }

    fun abmelden() {
        prefs.clear()
        state = AuthState()
        _angemeldet.value = false
    }

    val authService: AuthorizationService get() = dienst

    suspend fun token(): String = suspendCancellableCoroutine { k ->
        state.performActionWithFreshTokens(dienst) { accessToken, _, ex ->
            if (ex != null || accessToken == null) {
                k.resumeWithException(ex ?: IllegalStateException("kein Token"))
            } else {
                // Refresh kann den State ändern
                prefs.putString("auth", state.jsonSerializeString())
                k.resume(accessToken)
            }
        }
    }
}
