package de.roterfuchs.wahlkampf.anliegen

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class AnliegenStatus { NEU, WEITERGELEITET, IN_BEARBEITUNG, BEANTWORTET }

data class Kontakt(
    val vorname: String,
    val kontakt: String,
    val weg: String = "EMAIL",
    val sprache: String = "de",
    val einwilligungText: String? = null,
)

data class NeuesAnliegen(
    val gliederungId: UUID,
    val quelle: String,
    val thema: String,
    val text: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val kontakt: Kontakt? = null,
)

data class Schritt(val status: AnliegenStatus, val text: String?, val am: Instant)

data class Anliegen(
    val id: UUID,
    val nummer: Int,
    val quelle: String,
    val thema: String,
    val text: String,
    val stimmbezirk: String?,
    val status: AnliegenStatus,
    val zustaendig: String?,
    val stelle: Stelle?,
    val frist: LocalDate?,
    val antwortGewuenscht: Boolean,
    val erstellt: Instant,
    val verlauf: List<Schritt> = emptyList(),
    val token: String? = null,
)

enum class Stelle { ABTEILUNG, KANDIDIERENDE, FRAKTION, FACHREFERAT }

data class Zustaendig(val stelle: Stelle, val name: String, val beschreibung: String)

data class StatusAenderung(val status: AnliegenStatus, val text: String? = null)
