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

/** was an einer geöffneten Tür passiert ist */
enum class Ergebnis { GESPRAECH, MATERIAL, KEIN_INTERESSE }

data class Tuer(
    val id: UUID,
    val strasse: String,
    val hausnr: String,
    val klingeln: Int,
    val lat: Double,
    val lon: Double,
    val reihenfolge: Int,
    /** null heißt: noch nicht besucht */
    val geoeffnet: Int?,
    val gespraeche: Int,
    val material: Int,
    val keinInteresse: Int,
    val am: Instant?,
)

data class Route(val id: UUID, val name: String, val kampagneId: UUID, val tueren: List<Tuer>)

data class AnDerTuer(val ergebnis: Ergebnis, val antworten: Map<String, String> = emptyMap())

/**
 * Besuch an einem Haus (eine Zeile in haustuer.tuer ist eine Hausnummer).
 * @param klingeln so viele Haushalte hat das Haus laut Klingelschild, ersetzt den alten Wert
 * @param tueren je geöffnete Tür ein Eintrag, also genau [geoeffnet] Stück
 */
data class Besuch(val klingeln: Int, val geoeffnet: Int, val tueren: List<AnDerTuer> = emptyList()) {
    fun stimmt() = klingeln in 1..MAX_KLINGELN && geoeffnet in 0..klingeln && tueren.size == geoeffnet &&
        tueren.all { t -> t.antworten.size <= 20 && t.antworten.all { (f, a) -> f.length <= 40 && a.length <= 200 } }

    companion object {
        // größer ist in Lichtenberg auch kein Plattenbau-Eingang
        const val MAX_KLINGELN = 200
    }
}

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
