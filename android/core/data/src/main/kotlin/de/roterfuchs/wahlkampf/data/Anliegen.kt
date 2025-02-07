package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException
import java.time.Instant

@Serializable
data class AnliegenKontakt(
    val vorname: String,
    val kontakt: String,
    val weg: String = "EMAIL",
    val sprache: String = "de",
    val einwilligungText: String? = null,
)

@Serializable
data class NeuesAnliegen(
    val gliederungId: String,
    val quelle: String,
    val thema: String,
    val text: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val kontakt: AnliegenKontakt? = null,
)

@Serializable
data class Schritt(val status: String, val text: String? = null, @Serializable(InstantSerializer::class) val am: Instant)

@Serializable
data class Anliegen(
    val id: String,
    val nummer: Int,
    val quelle: String,
    val thema: String,
    val text: String,
    val stimmbezirk: String? = null,
    val status: String,
    val zustaendig: String? = null,
    val stelle: Stelle? = null,
    val frist: String? = null,
    val antwortGewuenscht: Boolean = false,
    @Serializable(InstantSerializer::class) val erstellt: Instant,
    val verlauf: List<Schritt> = emptyList(),
)

@Serializable
enum class Stelle { ABTEILUNG, KANDIDIERENDE, FRAKTION, FACHREFERAT }

@Serializable
data class Zustaendig(val stelle: Stelle, val name: String, val beschreibung: String)

@Serializable
private data class NeuerStatus(val status: String, val text: String? = null)

val themen = listOf("Wohnen", "Bus und Bahn", "Kita und Schule", "Sicherheit", "Sauberkeit", "Anderes")

class AnliegenRepository(private val api: Api, private val abgleich: Abgleich) {

    init {
        abgleich.sender["ANLIEGEN"] = Sender { e ->
            with(api) { client.post("api/anliegen") { mitToken(); setBody(json.decodeFromString<NeuesAnliegen>(e.daten)) } }
        }
    }

    /** @return null wenn offline gemerkt */
    suspend fun aufnehmen(a: NeuesAnliegen): Anliegen? = try {
        with(api) { client.post("api/anliegen") { mitToken(); setBody(a) }.body() }
    } catch (e: IOException) {
        abgleich.merken("ANLIEGEN", a.thema, json.encodeToString(a))
        null
    }

    suspend fun liste(gliederung: String): List<Anliegen> = with(api) {
        client.get("api/anliegen") { mitToken(); parameter("gliederung", gliederung) }.body()
    }

    suspend fun eins(id: String): Anliegen = with(api) { client.get("api/anliegen/$id") { mitToken() }.body() }

    suspend fun stellen(id: String): List<Zustaendig> = with(api) { client.get("api/anliegen/$id/stellen") { mitToken() }.body() }

    suspend fun weiterleiten(id: String, an: Zustaendig): Anliegen = with(api) {
        client.post("api/anliegen/$id/weiterleiten") { mitToken(); setBody(an) }.body()
    }

    suspend fun beantwortet(id: String, text: String?): Anliegen = with(api) {
        client.patch("api/anliegen/$id/status") { mitToken(); setBody(NeuerStatus("BEANTWORTET", text)) }.body()
    }
}
