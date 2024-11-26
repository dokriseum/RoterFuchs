package de.roterfuchs.wahlkampf.data

import android.net.Uri
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL

// AppAuth will von sich aus nur https. Keycloak läuft lokal aber ohne TLS.
// Nur für Entwicklung, vor dem Pilot raus!
object HttpVerbindung : ConnectionBuilder {
    override fun openConnection(uri: Uri): HttpURLConnection =
        (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 10_000
            instanceFollowRedirects = false
        }
}
