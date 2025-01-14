package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException
import java.time.Instant

@Serializable
data class Frage(val id: String, val text: String, val antworten: List<String>, val vonAbteilung: Boolean = false)

@Serializable
data class Kampagne(val id: String, val titel: String, val beschreibung: String? = null, val bis: String? = null, val fragen: List<Frage>)

@Serializable
data class RouteKurz(val id: String, val name: String, val haushalte: Int, val erledigt: Int, val team: List<String>)

@Serializable
enum class Ergebnis(val text: String) {
    NICHT_GEOEFFNET("Nicht geöffnet"),
    GESPRAECH("Gespräch"),
    MATERIAL("Material abgegeben"),
    KEIN_INTERESSE("Kein Interesse"),
}

@Serializable
data class Tuer(
    val id: String,
    val strasse: String,
    val hausnr: String,
    val klingeln: Int,
    val lat: Double,
    val lon: Double,
    val reihenfolge: Int,
    val ergebnis: Ergebnis? = null,
    @Serializable(InstantSerializer::class) val am: Instant? = null,
) {
    val adresse get() = "$strasse $hausnr"
}

@Serializable
data class Route(val id: String, val name: String, val kampagneId: String, val tueren: List<Tuer>) {
    val haushalte get() = tueren.sumOf { it.klingeln }
    val erledigt get() = tueren.filter { it.ergebnis != null }.sumOf { it.klingeln }
    val naechste get() = tueren.firstOrNull { it.ergebnis == null }
}

@Serializable
data class Einwand(val satz: String, val antwort: String)

@Serializable
data class Leitfaden(
    val einstieg: String,
    val kernbotschaft: String,
    val einwaende: List<Einwand> = emptyList(),
    val unangenehm: String? = null,
    val stand: String? = null,
)

@Serializable
data class Besuch(val ergebnis: Ergebnis, val antworten: Map<String, String> = emptyMap())

class HaustuerRepository(private val api: Api, private val abgleich: Abgleich) {

    // die Route bleibt im Speicher, falls zwischendurch das Netz weg ist
    private val routen = mutableMapOf<String, Route>()
    private val kampagnen = mutableMapOf<String, Kampagne>()

    init {
        abgleich.sender["BESUCH"] = Sender { e ->
            val b = json.decodeFromString<Besuch>(e.daten)
            with(api) { client.post("api/haustuer/tueren/${e.ziel}/besuch") { mitToken(); setBody(b) } }
        }
    }

    suspend fun kampagnen(gliederung: String): List<Kampagne> = with(api) {
        client.get("api/haustuer/kampagnen") { mitToken(); parameter("gliederung", gliederung) }.body<List<Kampagne>>()
    }.onEach { kampagnen[it.id] = it }

    fun fragen(kampagne: String) = kampagnen[kampagne]?.fragen.orEmpty()

    suspend fun routen(kampagne: String, gliederung: String): List<RouteKurz> = with(api) {
        client.get("api/haustuer/kampagnen/$kampagne/routen") { mitToken(); parameter("gliederung", gliederung) }.body()
    }

    suspend fun route(id: String): Route = try {
        with(api) { client.get("api/haustuer/routen/$id") { mitToken() }.body<Route>() }.also { routen[id] = it }
    } catch (e: IOException) {
        routen[id] ?: throw e
    }

    suspend fun besuchen(route: String, tuer: String, b: Besuch) {
        try {
            with(api) { client.post("api/haustuer/tueren/$tuer/besuch") { mitToken(); setBody(b) } }
        } catch (e: IOException) {
            abgleich.merken("BESUCH", tuer, json.encodeToString(b))
        }
        routen[route]?.let { r ->
            routen[route] = r.copy(tueren = r.tueren.map { if (it.id == tuer) it.copy(ergebnis = b.ergebnis, am = Instant.now()) else it })
        }
    }

    fun ausSpeicher(id: String) = routen[id]

    // FIXME nur im Speicher, nach Neustart der App ohne Netz weg
    private val leitfaeden = mutableMapOf<String, Leitfaden>()

    suspend fun leitfaden(kampagne: String): Leitfaden = try {
        with(api) { client.get("api/haustuer/kampagnen/$kampagne/leitfaden") { mitToken() }.body<Leitfaden>() }
            .also { leitfaeden[kampagne] = it }
    } catch (e: IOException) {
        leitfaeden[kampagne] ?: throw e
    }

    fun leitfadenOffline(kampagne: String) = kampagne in leitfaeden
}
