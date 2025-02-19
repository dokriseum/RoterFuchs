package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.Serializable

@Serializable
data class Ich(val id: String, val name: String? = null, val rollen: List<RollenZuordnung> = emptyList())

@Serializable
data class RollenZuordnung(val gliederungId: String, val gliederung: String, val typ: String, val rolle: String)

class KontoRepository(private val api: Api) {

    private var zwischenspeicher: Ich? = null

    suspend fun ich(neuLaden: Boolean = false): Ich {
        if (!neuLaden) zwischenspeicher?.let { return it }
        val ich: Ich = with(api) { client.get("api/me") { mitToken() }.body() }
        zwischenspeicher = ich
        return ich
    }

    /** DS-05, als JSON so wie der Server es liefert */
    suspend fun export(): String = with(api) { client.get("api/me/export") { mitToken() }.bodyAsText() }

    suspend fun loeschen() {
        with(api) { client.delete("api/me") { mitToken() } }
        zwischenspeicher = null
    }

    fun vergessen() {
        zwischenspeicher = null
    }
}
