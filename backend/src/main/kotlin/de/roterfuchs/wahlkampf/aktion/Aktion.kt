package de.roterfuchs.wahlkampf.aktion

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class AktionsTyp { INFOSTAND, HAUSTUER, PLAKATE, VERTEILEN, VERANSTALTUNG }

enum class Sichtbarkeit { GLIEDERUNG, PARTEIWEIT, OEFFENTLICH }

data class Ort(val lat: Double, val lon: Double)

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
)

/** Erstmal nur wöchentlich, z. B. jeden Samstag Wochenmarkt. bis ist inklusive. */
data class Wiederholung(val bis: LocalDate)

data class NeueSchicht(val beginn: Instant, val ende: Instant, val plaetze: Int = 2)
