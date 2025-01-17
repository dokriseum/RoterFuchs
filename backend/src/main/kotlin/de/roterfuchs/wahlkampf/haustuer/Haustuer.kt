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

data class Einwand(val satz: String, val antwort: String)

data class Leitfaden(
    val einstieg: String,
    val kernbotschaft: String,
    val einwaende: List<Einwand> = emptyList(),
    val unangenehm: String? = null,
    val stand: java.time.LocalDate? = null,
)

data class AntwortZahl(val antwort: String, val anzahl: Int)

data class FrageAuswertung(val frageId: String, val text: String, val antworten: List<AntwortZahl>?)

data class Auswertung(val haushalte: Int, val routenMitgezaehlt: Int, val routenZuKlein: Int, val fragen: List<FrageAuswertung>)

data class NeueRoute(val name: String, val gliederungId: UUID, val flaeche: com.fasterxml.jackson.databind.JsonNode, val team: List<UUID> = emptyList())

data class RouteAngelegt(val route: RouteKurz, val gehoertZu: List<String>)
