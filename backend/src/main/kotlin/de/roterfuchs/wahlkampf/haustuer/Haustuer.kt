package de.roterfuchs.wahlkampf.haustuer

import java.time.Instant
import java.util.UUID

data class Frage(val id: String, val text: String, val antworten: List<String>, val vonAbteilung: Boolean = false)

data class Kampagne(val id: UUID, val titel: String, val beschreibung: String?, val bis: java.time.LocalDate?, val fragen: List<Frage>)

data class RouteKurz(
    val id: UUID,
    val name: String,
    val haushalte: Int,
    val erledigt: Int,
    val team: List<String>,
)

enum class Ergebnis { NICHT_GEOEFFNET, GESPRAECH, MATERIAL, KEIN_INTERESSE }

data class Tuer(
    val id: UUID,
    val strasse: String,
    val hausnr: String,
    val klingeln: Int,
    val lat: Double,
    val lon: Double,
    val reihenfolge: Int,
    val ergebnis: Ergebnis?,
    val am: Instant?,
)

data class Route(val id: UUID, val name: String, val kampagneId: UUID, val tueren: List<Tuer>)

data class Besuch(val ergebnis: Ergebnis, val antworten: Map<String, String> = emptyMap())
