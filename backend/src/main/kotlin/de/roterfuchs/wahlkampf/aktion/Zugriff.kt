package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/**
 * Wer welche Aktion sehen und bearbeiten darf. Was jemand nicht sehen darf,
 * gibt es für sie oder ihn auch nicht (404 statt 403).
 */
@Service
class AktionZugriff(private val repo: AktionRepository, private val konten: Konten, private val jdbc: JdbcClient) {

    fun darfSehen(person: UUID, a: Aktion): Boolean = when (a.sichtbarkeit) {
        Sichtbarkeit.OEFFENTLICH -> true
        Sichtbarkeit.PARTEIWEIT -> konten.istMitglied(person) || konten.hatRolle(person, a.gliederungId, *Rolle.MITGLIEDER)
        Sichtbarkeit.GLIEDERUNG -> konten.hatRolle(person, a.gliederungId, *Rolle.MITGLIEDER)
    }

    fun sichtbar(id: UUID, person: UUID): Aktion =
        repo.finde(id, person)?.takeIf { darfSehen(person, it) } ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    fun dabei(aktion: UUID, person: UUID): Boolean = jdbc.sql(
        """
        select count(*) from aktion.teilnahme t join aktion.schicht s on s.id = t.schicht_id
        where s.aktion_id = :a and t.person_id = :p and t.status = 'ANGEMELDET'
        """
    )
        .param("a", aktion)
        .param("p", person)
        .query(Int::class.java)
        .single() > 0

    /** Strichliste, Nachbereitung lesen: wer dabei ist oder in der Gliederung Mitglied */
    fun mitwirkend(id: UUID, person: UUID): Aktion {
        val a = sichtbar(id, person)
        if (!dabei(id, person) && !konten.hatRolle(person, a.gliederungId, *Rolle.MITGLIEDER)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        return a
    }

    /** Nachbereitung speichern: wer dabei war oder koordiniert */
    fun verantwortlich(id: UUID, person: UUID): Aktion {
        val a = sichtbar(id, person)
        if (!dabei(id, person) && !konten.hatRolle(person, a.gliederungId, *Rolle.LEITUNG)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
        return a
    }

    fun leitend(id: UUID, person: UUID): Aktion {
        val a = repo.finde(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        konten.pruefen(person, a.gliederungId, *Rolle.LEITUNG)
        return a
    }
}
