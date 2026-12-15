package de.roterfuchs.wahlkampf.data

import android.net.Uri
import net.openid.appauth.connectivity.ConnectionBuilder
import net.openid.appauth.connectivity.DefaultConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL

// AppAuth will von sich aus nur https. Keycloak läuft lokal aber ohne TLS.
// Deshalb nur im Debug-Build, siehe [verbindung].
object HttpVerbindung : ConnectionBuilder {
    override fun openConnection(uri: Uri): HttpURLConnection =
        (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 10_000
            instanceFollowRedirects = false
        }
}

/** http nur im Debug-Build für das lokale Keycloak, im Release besteht AppAuth auf https */
val verbindung: ConnectionBuilder get() = if (BuildConfig.DEBUG) HttpVerbindung else DefaultConnectionBuilder.INSTANCE
