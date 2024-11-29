package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
enum class AktionsTyp(val text: String) {
    INFOSTAND("Infostand"),
    HAUSTUER("Haustür"),
    PLAKATE("Plakate"),
    VERTEILEN("Verteilen"),
    VERANSTALTUNG("Veranstaltung"),
}

@Serializable
enum class Sichtbarkeit(val text: String) { GLIEDERUNG("Abteilung"), PARTEIWEIT("parteiweit"), OEFFENTLICH("öffentlich") }

@Serializable
data class Ort(val lat: Double, val lon: Double)

@Serializable
data class Schicht(
    val id: String,
    @Serializable(InstantSerializer::class) val beginn: Instant,
    @Serializable(InstantSerializer::class) val ende: Instant,
    val plaetze: Int,
    val angemeldet: Int = 0,
    val warteliste: Int = 0,
    val meinStatus: String? = null,
) {
    val frei get() = (plaetze - angemeldet).coerceAtLeast(0)
}

@Serializable
data class Aktion(
    val id: String,
    val gliederungId: String,
    val typ: AktionsTyp,
    val titel: String,
    val ortText: String? = null,
    val ort: Ort? = null,
    @Serializable(InstantSerializer::class) val beginn: Instant,
    @Serializable(InstantSerializer::class) val ende: Instant,
    val treffpunkt: String? = null,
    val personenBenoetigt: Int? = null,
    val material: String? = null,
    val sichtbarkeit: Sichtbarkeit = Sichtbarkeit.GLIEDERUNG,
    val schichten: List<Schicht> = emptyList(),
) {
    val frei get() = schichten.sumOf { it.frei }
    val binDabei get() = schichten.any { it.meinStatus != null }
}

class AktionenRepository(private val api: Api) {

    suspend fun liste(gliederung: String, von: Instant? = null): List<Aktion> = with(api) {
        client.get("api/aktionen") {
            mitToken()
            parameter("gliederung", gliederung)
            if (von != null) parameter("von", von.toString())
        }.body()
    }

    suspend fun eine(id: String): Aktion = with(api) {
        client.get("api/aktionen/$id") { mitToken() }.body()
    }

    suspend fun anmelden(aktion: String, schicht: String): Aktion = with(api) {
        client.post("api/aktionen/$aktion/schichten/$schicht/teilnahme") { mitToken() }.body()
    }

    suspend fun abmelden(aktion: String, schicht: String): Aktion = with(api) {
        client.delete("api/aktionen/$aktion/schichten/$schicht/teilnahme") { mitToken() }.body()
    }
}
