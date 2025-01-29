package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class Ausgeliehen(
    val id: String,
    val personId: String,
    val name: String,
    val aktionId: String? = null,
    val anzahl: Int = 1,
    @Serializable(InstantSerializer::class) val bis: Instant? = null,
)

@Serializable
data class Gegenstand(
    val id: String,
    val name: String,
    val art: String,
    val anzahl: Int,
    val frei: Int,
    val knapp: Boolean = false,
    val lagerort: String? = null,
    val ausgeliehen: List<Ausgeliehen> = emptyList(),
) {
    val verbrauch get() = art == "VERBRAUCH"
}

@Serializable
data class Ausleihen(val aktionId: String? = null, val anzahl: Int = 1, @Serializable(InstantSerializer::class) val bis: Instant? = null)

class MaterialRepository(private val api: Api) {

    suspend fun liste(gliederung: String): List<Gegenstand> = with(api) {
        client.get("api/material") { mitToken(); parameter("gliederung", gliederung) }.body()
    }

    suspend fun zurAktion(aktion: String): List<Ausgeliehen> = with(api) {
        client.get("api/aktionen/$aktion/material") { mitToken() }.body()
    }

    suspend fun ausleihen(id: String, a: Ausleihen) {
        with(api) { client.post("api/material/$id/ausleihen") { mitToken(); setBody(a) } }
    }

    suspend fun zurueck(ausleihe: String) {
        with(api) { client.post("api/material/ausleihe/$ausleihe/zurueck") { mitToken() } }
    }
}
