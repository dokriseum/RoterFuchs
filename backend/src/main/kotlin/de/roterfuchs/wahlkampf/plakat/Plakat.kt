package de.roterfuchs.wahlkampf.plakat

import java.time.Instant
import java.util.UUID

enum class Format { A1, A0, DREIECKSTAENDER, GROSSFLAECHE }

enum class Traeger { LATERNE, BAUM, ZAUN, SONSTIGES }

enum class PlakatStatus { HAENGT, BESCHAEDIGT, ENTWENDET, ABGEHAENGT }

data class Motiv(val id: UUID, val name: String, val beschreibung: String?, val ersetztDurch: UUID?)

data class Plakat(
    val id: UUID,
    val nummer: Long,
    val gliederungId: UUID,
    val motivId: UUID?,
    val format: Format,
    val traeger: Traeger,
    val lat: Double,
    val lon: Double,
    val status: PlakatStatus,
    val gesetztAm: Instant,
    val statusAm: Instant,
    val gesetztVon: UUID? = null,
    val gesetztVonName: String? = null,
)

data class NeuesPlakat(
    val id: UUID,
    val gliederungId: UUID,
    val motivId: UUID?,
    val format: Format,
    val traeger: Traeger,
    val lat: Double,
    val lon: Double,
    val gesetztAm: Instant = Instant.now(),
)

data class StatusAenderung(val status: PlakatStatus, val am: Instant = Instant.now())
