package de.roterfuchs.wahlkampf.demo

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.roterfuchs.wahlkampf.Demo
import de.roterfuchs.wahlkampf.data.Sitzung
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Zeile
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import okhttp3.Interceptor
import java.util.concurrent.TimeUnit

private const val PRAEFIX = "demo:"

/**
 * Offline-Demo für die dev-Variante. Die Anmeldung legt einen AuthState mit
 * einem erfundenen Token „demo:<kennung>“ an, alles mit diesem Token beantwortet
 * der [DemoServer] im Speicher. Ein Server oder Keycloak wird nicht gebraucht.
 */
class OfflineDemo(app: Application, private val sitzung: Sitzung) : Demo {

    private val server = DemoServer()
    private val prefs = app.getSharedPreferences("demo", Context.MODE_PRIVATE)

    // ohne Konto gibt es kein Token, dann merken wir uns, dass der Gast aus der Demo kommt
    private var gast: Boolean
        get() = prefs.getBoolean("gast", false)
        set(value) = prefs.edit().putBoolean("gast", value).apply()

    override val abfangen = Interceptor { chain ->
        val req = chain.request()
        val token = req.header("Authorization")?.removePrefix("Bearer ")
        val konto = token?.takeIf { it.startsWith(PRAEFIX) }?.let { testkonto(it.removePrefix(PRAEFIX)) }
        if (konto == null && !(gast && token == null)) return@Interceptor chain.proceed(req)

        server.antwort(req, konto)
    }

    /** baut die Anmeldung so nach, wie AppAuth sie nach dem Login speichert */
    fun anmelden(konto: Testkonto) {
        gast = false
        val konfig = AuthorizationServiceConfiguration(Uri.parse("https://demo.invalid/auth"), Uri.parse("https://demo.invalid/token"))
        val anfrage = AuthorizationRequest.Builder(
            konfig, "demo", ResponseTypeValues.CODE, Uri.parse("de.roterfuchs.wahlkampf:/oauth2redirect"),
        ).build()
        val antwort = AuthorizationResponse.Builder(anfrage).setAuthorizationCode("demo").build()
        val token = TokenResponse.Builder(antwort.createTokenExchangeRequest())
            .setTokenType("Bearer")
            .setAccessToken(PRAEFIX + konto.kennung)
            .setAccessTokenExpirationTime(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(365))
            .build()
        sitzung.gliederungId = konto.rollen.first().first
        sitzung.speichern(AuthState(antwort, token, null))
    }

    @Composable
    override fun Anmeldebereich(ohneKonto: () -> Unit) {
        var offen by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { gast = false }
        RahmenKnopf("Offline-Demo ohne Server", { offen = true })
        if (offen) {
            AlertDialog(
                onDismissRequest = { offen = false },
                title = { Text("Als wer anmelden?") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Gruppe {
                            testkonten.forEachIndexed { i, k ->
                                if (i > 0) Trenner()
                                Zeile(k.name, untertitel = k.text, symbol = Icons.Outlined.Person, onClick = {
                                    offen = false
                                    anmelden(k)
                                })
                            }
                            Trenner()
                            Zeile("Gast", untertitel = "Ohne Konto, sieht nur öffentliche Aktionen", symbol = Icons.Outlined.PersonOutline, onClick = {
                                offen = false
                                gast = true
                                ohneKonto()
                            })
                        }
                    }
                },
                confirmButton = { TextKnopf("Abbrechen", { offen = false }) },
            )
        }
    }
}
