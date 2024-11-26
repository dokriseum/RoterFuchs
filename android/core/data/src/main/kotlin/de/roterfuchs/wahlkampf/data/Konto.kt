package de.roterfuchs.wahlkampf.data

import io.ktor.client.call.body
import io.ktor.client.request.get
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

    fun vergessen() {
        zwischenspeicher = null
    }
}
