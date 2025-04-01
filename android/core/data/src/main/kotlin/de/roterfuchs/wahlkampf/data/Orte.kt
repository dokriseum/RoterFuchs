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

    suspend fun beste(gliederung: String, typ: OrtTyp): List<GuterOrt> = with(api) {
        client.get("api/orte") { mitToken(); parameter("gliederung", gliederung); parameter("typ", typ.name) }.body()
    }
}
