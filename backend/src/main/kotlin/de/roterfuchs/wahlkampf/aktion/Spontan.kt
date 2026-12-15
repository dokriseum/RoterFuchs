package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import de.roterfuchs.wahlkampf.ungueltig
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

data class Spontanaktion(
    val gliederungId: UUID,
    val typ: AktionsTyp,
    val ort: Ort,
    val ortText: String? = null,
    val inEinerStunde: Boolean = false,
    val umkreis: Boolean = true,
    val ganzeAbteilung: Boolean = false,
)

/** Wird von der Benachrichtigung abgeholt, siehe Modul benachrichtigung */
data class SpontanaktionGestartet(
    val aktionId: UUID,
    val gliederungId: UUID,
    val typ: AktionsTyp,
    val ort: Ort,
    val beginn: Instant,
    val umkreisMeter: Int?,
    val ganzeAbteilung: Boolean,
    val von: UUID,
)

private val titel = mapOf(
    AktionsTyp.PLAKATE to "Plakatieren",
    AktionsTyp.VERTEILEN to "Verteilen",
    AktionsTyp.INFOSTAND to "Infostand",
    AktionsTyp.HAUSTUER to "Haustür",
)

@Service
class Spontanaktionen(
    private val repo: AktionRepository,
    private val teilnahmen: Teilnahmen,
    private val events: ApplicationEventPublisher,
) {

    @Transactional
    fun starten(s: Spontanaktion, von: UUID): UUID {
        val beginn = if (s.inEinerStunde) {
            Instant.now().plus(1, ChronoUnit.HOURS)
        } else {
            Instant.now()
        }.truncatedTo(ChronoUnit.MINUTES)
        val id = repo.anlegen(
            NeueAktion(
                gliederungId = s.gliederungId,
                typ = s.typ,
                titel = titel[s.typ] ?: s.typ.name,
                ortText = s.ortText,
                ort = s.ort,
                beginn = beginn,
                ende = beginn.plus(Duration.ofHours(2)),
                personenBenoetigt = 10,
                spontan = true,
            ),
            von,
        )
        // wer startet, ist dabei
        teilnahmen.anmelden(repo.finde(id)!!.schichten.first().id, von)
        events.publishEvent(
            SpontanaktionGestartet(id, s.gliederungId, s.typ, s.ort, beginn, if (s.umkreis) 2000 else null, s.ganzeAbteilung, von),
        )
        return id
    }
}

@RestController
class SpontanController(private val spontan: Spontanaktionen, private val repo: AktionRepository, private val konten: Konten) {

    @PostMapping("/api/aktionen/spontan")
    @ResponseStatus(HttpStatus.CREATED)
    fun starten(@AuthenticationPrincipal jwt: Jwt, @RequestBody s: Spontanaktion): Aktion {
        // Unterstützende dürfen mitmachen, aber nichts starten
        konten.pruefen(jwt.personId(), s.gliederungId, *Rolle.MITGLIEDER)
        if (!s.ort.gueltig()) ungueltig("Koordinate ungültig")
        if ((s.ortText?.length ?: 0) > 200) ungueltig("Ort zu lang")
        if (s.typ == AktionsTyp.VERANSTALTUNG) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Veranstaltung ist nicht spontan")
        val id = spontan.starten(s, jwt.personId())
        return repo.finde(id, jwt.personId())!!
    }
}
