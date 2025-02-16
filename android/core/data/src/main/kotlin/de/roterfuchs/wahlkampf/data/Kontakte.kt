package de.roterfuchs.wahlkampf.data

import de.roterfuchs.wahlkampf.data.lokal.Kontakt
import de.roterfuchs.wahlkampf.data.lokal.WahlkampfDb
import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class Einladung(val token: String, val link: String, @Serializable(InstantSerializer::class) val gueltigBis: Instant, val antrag: String)

class KontakteRepository(private val api: Api, private val db: WahlkampfDb) {

    fun suchen(text: String): Flow<List<Kontakt>> = db.kontakte().suchen("%${text.trim()}%")

    suspend fun speichern(k: Kontakt) = db.kontakte().speichern(k)

    suspend fun loeschen(id: Long) = db.kontakte().loeschen(id)

    suspend fun einladen(gliederung: String): Einladung = with(api) {
        client.post("api/einladungen") { mitToken(); parameter("gliederung", gliederung) }.body()
    }
}
