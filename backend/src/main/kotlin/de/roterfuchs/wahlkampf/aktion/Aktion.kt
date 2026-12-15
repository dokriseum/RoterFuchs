package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.ungueltig
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class AktionsTyp { INFOSTAND, HAUSTUER, PLAKATE, VERTEILEN, VERANSTALTUNG }

enum class Sichtbarkeit { GLIEDERUNG, PARTEIWEIT, OEFFENTLICH }

data class Ort(val lat: Double, val lon: Double) {
    fun gueltig() = lat in -90.0..90.0 && lon in -180.0..180.0
}

enum class TeilnahmeStatus { ANGEMELDET, WARTELISTE }

data class Schicht(
    val id: UUID,
    val beginn: Instant,
    val ende: Instant,
    val plaetze: Int,
    val angemeldet: Int = 0,
    val warteliste: Int = 0,
    val meinStatus: TeilnahmeStatus? = null,
)

data class Aktion(
    val id: UUID,
    val gliederungId: UUID,
    val typ: AktionsTyp,
    val titel: String,
    val ortText: String?,
    val ort: Ort?,
    val beginn: Instant,
    val ende: Instant,
    val treffpunkt: String?,
    val personenBenoetigt: Int?,
    val material: String?,
    val ansprechpersonId: UUID?,
    val sichtbarkeit: Sichtbarkeit,
    val spontan: Boolean = false,
    val schichten: List<Schicht> = emptyList(),
    val serieId: UUID? = null,
)

data class NeueAktion(
    val gliederungId: UUID,
    val typ: AktionsTyp,
    val titel: String,
    val ortText: String? = null,
    val ort: Ort? = null,
    val beginn: Instant,
    val ende: Instant,
    val treffpunkt: String? = null,
    val personenBenoetigt: Int? = null,
    val material: String? = null,
    val ansprechpersonId: UUID? = null,
    val sichtbarkeit: Sichtbarkeit = Sichtbarkeit.GLIEDERUNG,
    val schichten: List<NeueSchicht> = emptyList(),
    val spontan: Boolean = false,
    val wiederholung: Wiederholung? = null,
) {
    fun pruefen() {
        if (titel.isBlank() || titel.length > 120) ungueltig("Titel fehlt oder ist zu lang")
        if ((ortText?.length ?: 0) > 200 || (treffpunkt?.length ?: 0) > 200) ungueltig("Ort zu lang")
        if ((material?.length ?: 0) > 500) ungueltig("Material zu lang")
        if (ort != null && !ort.gueltig()) ungueltig("Koordinate ungültig")
        if (personenBenoetigt != null && personenBenoetigt !in 1..500) ungueltig("Personen 1 bis 500")
        if (schichten.size > 20) ungueltig("Höchstens 20 Schichten")
        if (schichten.any { it.plaetze !in 1..100 || !it.ende.isAfter(it.beginn) }) ungueltig("Schicht ungültig")
        if (spontan) ungueltig("Spontanaktionen über /spontan")
    }
}

/** Erstmal nur wöchentlich, z. B. jeden Samstag Wochenmarkt. bis ist inklusive. */
data class Wiederholung(val bis: LocalDate)

data class NeueSchicht(val beginn: Instant, val ende: Instant, val plaetze: Int = 2)
