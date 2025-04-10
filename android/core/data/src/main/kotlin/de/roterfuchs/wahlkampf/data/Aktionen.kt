package de.roterfuchs.wahlkampf.data

import de.roterfuchs.wahlkampf.data.lokal.AktionEintrag
import de.roterfuchs.wahlkampf.data.lokal.WahlkampfDb
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException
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
    val spontan: Boolean = false,
    val schichten: List<Schicht> = emptyList(),
    val serieId: String? = null,
) {
    val frei get() = schichten.sumOf { it.frei }
    val binDabei get() = schichten.any { it.meinStatus != null }
}

@Serializable
data class Genehmigung(val behoerde: String, val aktenzeichen: String? = null, val status: String, val bis: String? = null)

@Serializable
data class Strichliste(val gespraeche: Int = 0, val flyer: Int = 0, val unterstuetzende: Int = 0) {
    operator fun plus(o: Strichliste) = Strichliste(gespraeche + o.gespraeche, flyer + o.flyer, unterstuetzende + o.unterstuetzende)
}

@Serializable
data class GastAnmeldung(val schichtId: String, val vorname: String, val kontakt: String, val einverstanden: Boolean)

@Serializable
data class Spontanaktion(
    val gliederungId: String,
    val typ: AktionsTyp,
    val ort: Ort,
    val ortText: String? = null,
    val inEinerStunde: Boolean = false,
    val umkreis: Boolean = true,
    val ganzeAbteilung: Boolean = false,
)

@Serializable
data class Nachbereitung(
    val teilnehmende: Int = 0,
    val flyer: Int = 0,
    val plakate: Int = 0,
    val gespraeche: Int = 0,
    val freitext: String? = null,
    val fotos: Int = 0,
    @Serializable(InstantSerializer::class) val am: Instant? = null,
)

@Serializable
data class Wahlkreis(val gliederungId: String, val name: String, val aktionen: List<Aktion>)

class AktionenRepository(private val api: Api, private val db: WahlkampfDb, private val abgleich: Abgleich) {

    init {
        abgleich.sender["ANMELDEN"] = Sender { e ->
            val (a, s) = e.ziel.split("/")
            with(api) { client.post("api/aktionen/$a/schichten/$s/teilnahme") { mitToken() } }
        }
        abgleich.sender["STRICH"] = Sender { e ->
            with(api) { client.patch("api/aktionen/${e.ziel}/strichliste") { mitToken(); setBody(json.decodeFromString<Strichliste>(e.daten)) } }
        }
    }

    suspend fun liste(gliederung: String, von: Instant? = null): List<Aktion> {
        return try {
            val l: List<Aktion> = with(api) {
                client.get("api/aktionen") {
                    mitToken()
                    parameter("gliederung", gliederung)
                    if (von != null) parameter("von", von.toString())
                }.body()
            }
            db.aktionen().ersetzen(gliederung, l.map { AktionEintrag(it.id, gliederung, it.beginn.toEpochMilli(), json.encodeToString(it)) })
            l
        } catch (e: IOException) {
            db.aktionen().liste(gliederung).map { json.decodeFromString<Aktion>(it.json) }
        }
    }

    suspend fun eine(id: String): Aktion = try {
        with(api) { client.get("api/aktionen/$id") { mitToken() }.body() }
    } catch (e: IOException) {
        db.aktionen().eine(id)?.let { json.decodeFromString<Aktion>(it.json) } ?: throw e
    }

    /** Ohne Netz wird die Anmeldung gemerkt und die Anzeige schon mal angepasst. */
    suspend fun anmelden(aktion: String, schicht: String): Aktion = try {
        with(api) { client.post("api/aktionen/$aktion/schichten/$schicht/teilnahme") { mitToken() }.body() }
    } catch (e: IOException) {
        abgleich.merken("ANMELDEN", "$aktion/$schicht")
        val alt = eine(aktion)
        alt.copy(
            schichten = alt.schichten.map {
                if (it.id == schicht) it.copy(meinStatus = "ANGEMELDET", angemeldet = it.angemeldet + 1) else it
            },
        )
    }

    suspend fun abmelden(aktion: String, schicht: String): Aktion = with(api) {
        client.delete("api/aktionen/$aktion/schichten/$schicht/teilnahme") { mitToken() }.body()
    }

    // offline geht das nicht, Bescheid geben muss sofort raus
    suspend fun spontan(s: Spontanaktion): Aktion = with(api) {
        client.post("api/aktionen/spontan") {
            mitToken()
            setBody(s)
        }.body()
    }

    suspend fun genehmigung(id: String): Genehmigung? = runCatching {
        with(api) { client.get("api/aktionen/$id/genehmigung") { mitToken() }.body<Genehmigung?>() }
    }.getOrNull()

    suspend fun strichliste(id: String): Strichliste = with(api) { client.get("api/aktionen/$id/strichliste") { mitToken() }.body() }

    /** Schickt nur die Differenz. Ohne Netz wird sie gemerkt und später nachgereicht. */
    suspend fun zaehlen(id: String, d: Strichliste): Strichliste? = try {
        with(api) { client.patch("api/aktionen/$id/strichliste") { mitToken(); setBody(d) }.body() }
    } catch (e: IOException) {
        abgleich.merken("STRICH", id, json.encodeToString(d))
        null
    }

    // ohne Token, für Leute ohne Konto
    suspend fun oeffentliche(gliederung: String): List<Aktion> = with(api) {
        client.get("api/oeffentlich/aktionen") { parameter("gliederung", gliederung) }.body()
    }

    suspend fun alsGastAnmelden(a: GastAnmeldung) {
        with(api) { client.post("api/oeffentlich/anmeldung") { setBody(a) } }
    }

    /** null, wenn man nicht kandidiert */
    suspend fun wahlkreis(): Wahlkreis? = try {
        with(api) { client.get("api/aktionen/wahlkreis") { mitToken() }.body() }
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.Forbidden) null else throw e
    }

    suspend fun nachbereitung(id: String): Nachbereitung = with(api) { client.get("api/aktionen/$id/nachbereitung") { mitToken() }.body() }

    suspend fun nachbereiten(id: String, n: Nachbereitung): Nachbereitung = with(api) {
        client.put("api/aktionen/$id/nachbereitung") { mitToken(); setBody(n) }.body()
    }
}
