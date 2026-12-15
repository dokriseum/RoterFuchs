package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

@RestController
@RequestMapping("/api/aktionen")
class AktionController(
    private val repo: AktionRepository,
    private val teilnahmen: Teilnahmen,
    private val konten: Konten,
    private val zugriff: AktionZugriff,
) {

    @GetMapping
    fun liste(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam(required = false) von: Instant?,
        @RequestParam(required = false) bis: Instant?,
    ): List<Aktion> {
        val p = jwt.personId()
        val start = von ?: Instant.now().truncatedTo(ChronoUnit.DAYS)
        val ende = bis ?: start.plus(60, ChronoUnit.DAYS)
        if (ende.isBefore(start) || Duration.between(start, ende) > Duration.ofDays(400)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Zeitraum höchstens 400 Tage")
        }
        val alle = repo.inGliederungen(konten.gliederungenMitUnterbau(listOf(gliederung)), start, ende, p)
        val mitglied = konten.hatRolle(p, gliederung, *Rolle.MITGLIEDER)
        val parteiweit by lazy { mitglied || konten.istMitglied(p) }
        return alle.filter {
            when (it.sichtbarkeit) {
                Sichtbarkeit.OEFFENTLICH -> true
                Sichtbarkeit.PARTEIWEIT -> parteiweit
                Sichtbarkeit.GLIEDERUNG -> mitglied || zugriff.darfSehen(p, it)
            }
        }
    }

    @GetMapping("/{id}")
    fun eine(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Aktion = zugriff.sichtbar(id, jwt.personId())

    @PostMapping("/{id}/schichten/{schicht}/teilnahme")
    fun anmelden(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @PathVariable schicht: UUID): Aktion {
        val a = schichtVon(jwt, id, schicht)
        if (!a.ende.isAfter(Instant.now())) throw ResponseStatusException(HttpStatus.CONFLICT, "Aktion ist vorbei")
        teilnahmen.anmelden(schicht, jwt.personId())
        return eine(jwt, id)
    }

    @DeleteMapping("/{id}/schichten/{schicht}/teilnahme")
    fun abmelden(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @PathVariable schicht: UUID): Aktion {
        schichtVon(jwt, id, schicht)
        teilnahmen.abmelden(schicht, jwt.personId())
        return eine(jwt, id)
    }

    /** die Schicht muss zur Aktion in der URL gehören, sonst meldet man sich bei fremden Terminen an */
    private fun schichtVon(jwt: Jwt, id: UUID, schicht: UUID): Aktion {
        val a = zugriff.sichtbar(id, jwt.personId())
        if (a.schichten.none { it.id == schicht }) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return a
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun anlegen(@AuthenticationPrincipal jwt: Jwt, @RequestBody neu: NeueAktion): Aktion {
        if (!konten.hatRolle(jwt.personId(), neu.gliederungId, *Rolle.LEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Nur Koordination darf Aktionen anlegen")
        }
        neu.pruefen()
        if (!neu.ende.isAfter(neu.beginn)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Ende vor Beginn")
        val w = neu.wiederholung ?: return repo.finde(repo.anlegen(neu, jwt.personId()), jwt.personId())!!

        val termine = woechentlich(neu, w.bis)
        if (termine.isEmpty()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "bis liegt vor dem ersten Termin")
        if (termine.size > MAX_TERMINE) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Höchstens $MAX_TERMINE Termine auf einmal")
        }
        val serie = UUID.randomUUID()
        val ids = termine.map { repo.anlegen(it, jwt.personId(), serie) }
        return repo.finde(ids.first(), jwt.personId())!!
    }

    @DeleteMapping("/serien/{serie}")
    fun serieAbsagen(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable serie: UUID,
        @RequestParam(required = false) ab: Instant?,
    ): Map<String, Int> {
        val g = repo.gliederungDerSerie(serie) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (!konten.hatRolle(jwt.personId(), g, Rolle.KOORDINATION, Rolle.KAMPAGNENLEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        // TODO Angemeldete benachrichtigen, bisher sind die Termine einfach weg
        return mapOf("abgesagt" to repo.serieAbsagen(serie, ab ?: Instant.now()))
    }

    companion object {
        const val MAX_TERMINE = 26
        private val BERLIN = ZoneId.of("Europe/Berlin")

        /**
         * Rechnet in Berliner Zeit, damit der Stand nach der Zeitumstellung
         * weiter um 10 Uhr anfängt und nicht um 9 oder 11.
         */
        fun woechentlich(neu: NeueAktion, bis: LocalDate): List<NeueAktion> {
            val beginn = neu.beginn.atZone(BERLIN)
            val ende = neu.ende.atZone(BERLIN)
            val schichten = neu.schichten.map { it.beginn.atZone(BERLIN) to it.ende.atZone(BERLIN) }
            return generateSequence(0L) { it + 1 }
                .takeWhile { !beginn.plusWeeks(it).toLocalDate().isAfter(bis) }
                .take(MAX_TERMINE + 1)
                .map { w ->
                    neu.copy(
                        beginn = beginn.plusWeeks(w).toInstant(),
                        ende = ende.plusWeeks(w).toInstant(),
                        schichten = neu.schichten.zip(schichten) { s, (b, e) ->
                            s.copy(beginn = b.plusWeeks(w).toInstant(), ende = e.plusWeeks(w).toInstant())
                        },
                        wiederholung = null,
                    )
                }
                .toList()
        }
    }
}
