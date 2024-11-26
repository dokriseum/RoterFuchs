package de.roterfuchs.wahlkampf.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Hält den AuthState von AppAuth. Liegt (noch) unverschlüsselt in den SharedPreferences.
 * TODO: verschlüsseln, siehe SEC-04
 */
class Sitzung(context: Context) {

    private val prefs = context.getSharedPreferences("sitzung", Context.MODE_PRIVATE)
    private val dienst = AuthorizationService(
        context,
        AppAuthConfiguration.Builder().setConnectionBuilder(HttpVerbindung).build(),
    )

    var state: AuthState = prefs.getString("auth", null)?.let { AuthState.jsonDeserialize(it) } ?: AuthState()
        private set

    private val _angemeldet = MutableStateFlow(state.isAuthorized)
    val angemeldet: StateFlow<Boolean> = _angemeldet.asStateFlow()

    var gliederungId: String?
        get() = prefs.getString("gliederung", null)
        set(value) = prefs.edit().putString("gliederung", value).apply()

    fun speichern(neu: AuthState) {
        state = neu
        prefs.edit().putString("auth", neu.jsonSerializeString()).apply()
        _angemeldet.value = neu.isAuthorized
    }

    fun abmelden() {
        prefs.edit().clear().apply()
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
                prefs.edit().putString("auth", state.jsonSerializeString()).apply()
                k.resume(accessToken)
            }
        }
    }
}
