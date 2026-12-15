package de.roterfuchs.wahlkampf.demo

import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.data.json
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** wie Api.kt, nur ohne Sitzung. Es darf nie ins Netz gehen, localhost:1 gibt es nicht. */
class DurchKtorTest {

    private val server = DemoServer()
    private val client = HttpClient(OkHttp) {
        engine {
            addInterceptor(
                Interceptor { c ->
                    val k = c.request().header("Authorization")?.removePrefix("Bearer demo:")?.let { testkonto(it) }
                    server.antwort(c.request(), k)
                },
            )
        }
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
    }

    @Test
    fun `Liste kommt als JSON an`() = runBlocking {
        val l: List<Aktion> = client.get("http://localhost:1/api/aktionen") {
            bearerAuth("demo:helga")
            parameter("gliederung", OV)
        }.body()
        assertTrue(l.size > 5)
        val ich: Ich = client.get("http://localhost:1/api/me") { bearerAuth("demo:lea") }.body()
        assertEquals("Lea Schulz", ich.name)
    }

    @Test
    fun `403 kommt als Fehler an`() = runBlocking {
        val e = runCatching { client.get("http://localhost:1/api/aktionen/wahlkreis") { bearerAuth("demo:tom") } }.exceptionOrNull()
        assertTrue(e is ClientRequestException)
        assertEquals(HttpStatusCode.Forbidden, (e as ClientRequestException).response.status)
    }

    @Test
    fun `Export ist Text`() = runBlocking {
        val csv: ByteArray = client.get("http://localhost:1/api/plakate/export.csv") { bearerAuth("demo:helga") }.body()
        assertTrue(String(csv).startsWith("nummer;"))
    }
}
