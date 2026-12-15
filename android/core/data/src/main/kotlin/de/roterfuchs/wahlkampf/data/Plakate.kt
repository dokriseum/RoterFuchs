package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException
import java.time.Instant
import java.util.UUID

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
    val gesetztVonName: String? = null,
)

@Serializable
data class AbhaengRoute(
    val wahltag: String,
    val frist: String,
    val gesamt: Int,
    val abgehaengt: Int,
    val route: List<Plakat>,
    val laengeMeter: Int,
    val ersterAbstandMeter: Int? = null,
)

@Serializable
data class Kontingent(val gliederung: String, val art: String, val genutzt: Int, val genehmigt: Int)

@Serializable
data class Motivtausch(val alt: String, val neu: String, val ab: String, val betroffen: Int)

@Serializable
data class Uebersicht(
    val bestellt: Int,
    val haengen: Int,
    val uebrig: Int,
    val kontingente: List<Kontingent> = emptyList(),
    val motivtausch: List<Motivtausch> = emptyList(),
)

sealed interface StatusErgebnis {
    data class Gespeichert(val plakat: Plakat) : StatusErgebnis
    data class Konflikt(val aktuell: Plakat) : StatusErgebnis
    data object Gemerkt : StatusErgebnis
}

@Serializable
data class StatusAenderung(val status: PlakatStatus, @Serializable(InstantSerializer::class) val am: Instant = Instant.now())

@Serializable
data class NeuesPlakat(
    val id: String = UUID.randomUUID().toString(),
    val gliederungId: String,
    val motivId: String?,
    val format: Format,
    val traeger: Traeger,
    val lat: Double,
    val lon: Double,
    @Serializable(InstantSerializer::class) val gesetztAm: Instant = Instant.now(),
)

class PlakatRepository(private val api: Api, private val abgleich: Abgleich) {

    init {
        abgleich.sender["PLAKAT"] = Sender { e ->
            val p = json.decodeFromString<NeuesPlakat>(e.daten)
            with(api) { client.post("api/plakate") { mitToken(); setBody(p) } }
        }
        abgleich.sender["STATUS"] = Sender { e ->
            val a = json.decodeFromString<StatusAenderung>(e.daten)
            with(api) {
                client.put("api/plakate/${e.ziel}/status") {
                    mitToken()
                    if (e.erzwingen) parameter("erzwingen", true)
                    setBody(a)
                }
            }
        }
    }

    suspend fun eins(id: String): Plakat = with(api) { client.get("api/plakate/$id") { mitToken() }.body() }

    suspend fun status(id: String, status: PlakatStatus, erzwingen: Boolean = false): StatusErgebnis {
        val a = StatusAenderung(status)
        return try {
            val p: Plakat = with(api) {
                client.put("api/plakate/$id/status") {
                    mitToken()
                    if (erzwingen) parameter("erzwingen", true)
                    setBody(a)
                }.body()
            }
            StatusErgebnis.Gespeichert(p)
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.Conflict) throw e
            StatusErgebnis.Konflikt(e.response.body())
        } catch (e: IOException) {
            abgleich.merken("STATUS", id, json.encodeToString(a))
            StatusErgebnis.Gemerkt
        }
    }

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

    /** @return false wenn offline gemerkt */
    suspend fun setzen(p: NeuesPlakat): Boolean = try {
        with(api) { client.post("api/plakate") { mitToken(); setBody(p) } }
        true
    } catch (e: IOException) {
        abgleich.merken("PLAKAT", p.id, json.encodeToString(p))
        false
    }

    suspend fun abhaengen(gliederung: String, ort: Ort): AbhaengRoute = with(api) {
        client.get("api/plakate/abhaengen") {
            mitToken()
            parameter("gliederung", gliederung)
            parameter("lat", ort.lat)
            parameter("lon", ort.lon)
        }.body()
    }

    suspend fun uebersicht(gliederung: String): Uebersicht = with(api) {
        client.get("api/plakate/uebersicht") { mitToken(); parameter("gliederung", gliederung) }.body()
    }

    /** @param art "csv" oder "geojson" */
    suspend fun export(gliederung: String, art: String): ByteArray = with(api) {
        client.get("api/plakate/export.$art") { mitToken(); parameter("gliederung", gliederung) }.body()
    }
}
