package de.roterfuchs.wahlkampf.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.Interceptor

val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** @param abfangen zusätzliche OkHttp-Interceptoren, in der dev-Variante die Offline-Demo */
class Api(private val sitzung: Sitzung, abfangen: List<Interceptor> = emptyList()) {

    val client = HttpClient(OkHttp) {
        engine { abfangen.forEach { addInterceptor(it) } }
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 5_000
        }
        install(Logging) {
            level = if (BuildConfig.DEBUG) LogLevel.INFO else LogLevel.NONE
            sanitizeHeader { it == HttpHeaders.Authorization }
        }
        defaultRequest {
            url(BuildConfig.API_URL + "/")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun HttpRequestBuilder.mitToken() {
        header(HttpHeaders.Authorization, "Bearer ${sitzung.token()}")
    }
}

/** true, wenn der Server mit 403 geantwortet hat: die Rolle darf das nicht sehen */
fun Throwable.verboten(): Boolean =
    this is ClientRequestException && response.status == HttpStatusCode.Forbidden
