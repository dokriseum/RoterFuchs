package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import de.roterfuchs.wahlkampf.ungueltig
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class Nachbereitung(
    val teilnehmende: Int = 0,
    val flyer: Int = 0,
    val plakate: Int = 0,
    val gespraeche: Int = 0,
    val freitext: String? = null,
    val fotos: Int = 0,
    val am: Instant? = null,
)

data class AuswertungZeile(val typ: AktionsTyp, val aktionen: Int, val teilnehmende: Int, val flyer: Int, val plakate: Int, val gespraeche: Int)

@RestController
class NachbereitungController(private val jdbc: JdbcClient, private val zugriff: AktionZugriff, private val konten: Konten) {

    /** gibt es noch keine, schlagen wir Werte aus Anmeldungen und Strichliste vor */
    @GetMapping("/api/aktionen/{id}/nachbereitung")
    fun lesen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Nachbereitung {
        zugriff.mitwirkend(id, jwt.personId())
        return gespeichert(id)
    }

    private fun gespeichert(id: UUID): Nachbereitung = jdbc.sql(
        "select teilnehmende, flyer, plakate, gespraeche, freitext, fotos, am from aktion.nachbereitung where aktion_id = :id"
    )
        .param("id", id)
        .query { rs, _ -> Nachbereitung(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getString(5), rs.getInt(6), rs.getTimestamp(7).toInstant()) }
        .optional()
        .orElseGet { vorschlag(id) }

    private fun vorschlag(id: UUID): Nachbereitung = jdbc.sql(
        """
        select (select count(*) from aktion.teilnahme t join aktion.schicht s on s.id = t.schicht_id
                 where s.aktion_id = :id and t.status = 'ANGEMELDET'),
               coalesce((select flyer from aktion.strichliste where aktion_id = :id), 0),
               coalesce((select gespraeche from aktion.strichliste where aktion_id = :id), 0)
        """
    )
        .param("id", id)
        .query { rs, _ -> Nachbereitung(teilnehmende = rs.getInt(1), flyer = rs.getInt(2), gespraeche = rs.getInt(3)) }
        .single()

    @PutMapping("/api/aktionen/{id}/nachbereitung")
    fun speichern(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody n: Nachbereitung): Nachbereitung {
        val a = zugriff.verantwortlich(id, jwt.personId())
        if (listOf(n.teilnehmende, n.flyer, n.plakate, n.gespraeche, n.fotos).any { it !in 0..100_000 }) ungueltig("Zahl ungültig")
        if ((n.freitext?.length ?: 0) > 2000) ungueltig("Freitext höchstens 2000 Zeichen")
        if (a.ende.isAfter(Instant.now())) throw ResponseStatusException(HttpStatus.CONFLICT, "Aktion läuft noch")
        jdbc.sql(
            """
            insert into aktion.nachbereitung (aktion_id, teilnehmende, flyer, plakate, gespraeche, freitext, fotos, von)
            values (:id, :t, :f, :p, :g, :x, :fo, :von)
            on conflict (aktion_id) do update set teilnehmende = excluded.teilnehmende, flyer = excluded.flyer,
                plakate = excluded.plakate, gespraeche = excluded.gespraeche, freitext = excluded.freitext,
                fotos = excluded.fotos, von = excluded.von, am = now()
            """
        )
            .param("id", id)
            .param("t", n.teilnehmende)
            .param("f", n.flyer)
            .param("p", n.plakate)
            .param("g", n.gespraeche)
            .param("x", n.freitext?.takeIf { it.isNotBlank() })
            .param("fo", n.fotos)
            .param("von", jwt.personId())
            .update()
        return gespeichert(id)
    }

    @GetMapping("/api/aktionen/auswertung")
    fun auswertung(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam(required = false) ab: LocalDate?,
    ): List<AuswertungZeile> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.LEITUNG)
        val g = konten.gliederungenMitUnterbau(listOf(gliederung))
        if (g.isEmpty()) return emptyList()
        return jdbc.sql(
            """
            select a.typ, count(*), sum(n.teilnehmende), sum(n.flyer), sum(n.plakate), sum(n.gespraeche)
              from aktion.nachbereitung n join aktion.aktion a on a.id = n.aktion_id
             where a.gliederung_id in (:g) and a.beginn >= :ab
             group by a.typ
             order by count(*) desc
            """
        )
            .param("g", g)
            .param("ab", (ab ?: LocalDate.of(2024, 11, 1)).atStartOfDay())
            .query { rs, _ -> AuswertungZeile(AktionsTyp.valueOf(rs.getString(1)), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6)) }
            .list()
    }
}
