package de.roterfuchs.wahlkampf.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

class Api(private val sitzung: Sitzung) {

    val client = HttpClient(OkHttp) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 5_000
        }
        install(Logging) { level = if (BuildConfig.DEBUG) LogLevel.INFO else LogLevel.NONE }
        defaultRequest {
            url(BuildConfig.API_URL + "/")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun HttpRequestBuilder.mitToken() {
        header(HttpHeaders.Authorization, "Bearer ${sitzung.token()}")
    }
}
