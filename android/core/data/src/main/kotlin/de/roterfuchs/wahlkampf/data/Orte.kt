package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable

@Serializable
enum class OrtTyp(val text: String) { INFOSTAND("Infostand"), VERTEILEN("Verteilen"), PLAKAT("Plakat") }

@Serializable
enum class Grund(val text: String) {
    LAUFKUNDSCHAFT("Laufkundschaft"),
    WETTERSCHUTZ("Wetterschutz"),
    STROM("Strom"),
    KONFLIKTE("Konflikte"),
    GENEHMIGUNG_SCHWIERIG("Genehmigung schwierig"),
}

@Serializable
enum class Tageszeit(val text: String) { VORMITTAG("Vormittag"), NACHMITTAG("Nachmittag"), ABEND("Abend") }

@Serializable
data class Warnung(val orte: Int, val text: String)

@Serializable
data class Bewertung(
    val gliederungId: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val typ: OrtTyp,
    val sterne: Int,
    val gruende: Set<Grund> = emptySet(),
)

@Serializable
data class GuterOrt(val name: String, val lat: Double, val lon: Double, val schnitt: Double, val anzahl: Int, val gruende: List<Grund> = emptyList())

class OrteRepository(private val api: Api) {

    suspend fun bewerten(b: Bewertung) {
        with(api) { client.post("api/orte/bewertungen") { mitToken(); setBody(b) } }
    }

    suspend fun beste(gliederung: String, typ: OrtTyp, zeit: Tageszeit? = null): List<GuterOrt> = with(api) {
        client.get("api/orte") {
            mitToken()
            parameter("gliederung", gliederung)
            parameter("typ", typ.name)
            if (zeit != null) parameter("zeit", zeit.name)
        }.body()
    }

    /** null heißt keine Warnung oder keine Koordination, der Server schickt dann nichts */
    suspend fun warnungen(gliederung: String): Warnung? = runCatching {
        with(api) { client.get("api/orte/warnungen") { mitToken(); parameter("gliederung", gliederung) }.body<Warnung>() }
    }.getOrNull()
}
