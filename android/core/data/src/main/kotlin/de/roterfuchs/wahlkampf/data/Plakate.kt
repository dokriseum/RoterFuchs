package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
enum class Format(val text: String) { A1("A1"), A0("A0"), DREIECKSTAENDER("Dreieckständer"), GROSSFLAECHE("Großfläche") }

@Serializable
enum class Traeger(val text: String) { LATERNE("Laterne"), BAUM("Baum"), ZAUN("Zaun"), SONSTIGES("Sonstiges") }

@Serializable
enum class PlakatStatus(val text: String) {
    HAENGT("hängt"),
    BESCHAEDIGT("beschädigt"),
    ENTWENDET("entwendet"),
    ABGEHAENGT("abgehängt"),
}

@Serializable
data class Motiv(val id: String, val name: String, val beschreibung: String? = null, val ersetztDurch: String? = null)

@Serializable
data class Plakat(
    val id: String,
    val nummer: Long = 0,
    val gliederungId: String,
    val motivId: String? = null,
    val format: Format,
    val traeger: Traeger,
    val lat: Double,
    val lon: Double,
    val status: PlakatStatus = PlakatStatus.HAENGT,
    @Serializable(InstantSerializer::class) val gesetztAm: Instant,
    @Serializable(InstantSerializer::class) val statusAm: Instant,
)

class PlakatRepository(private val api: Api) {

    private var motive: List<Motiv>? = null

    suspend fun motive(): List<Motiv> = motive ?: with(api) {
        client.get("api/plakate/motive") { mitToken() }.body<List<Motiv>>()
    }.also { motive = it }

    suspend fun liste(gliederung: String, motiv: String? = null, aelterAls: Instant? = null): List<Plakat> = with(api) {
        client.get("api/plakate") {
            mitToken()
            parameter("gliederung", gliederung)
            if (motiv != null) parameter("motiv", motiv)
            if (aelterAls != null) parameter("gesetztVor", aelterAls.toString())
        }.body()
    }
}
