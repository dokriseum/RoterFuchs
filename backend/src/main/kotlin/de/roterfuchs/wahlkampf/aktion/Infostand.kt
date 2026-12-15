package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.personId
import de.roterfuchs.wahlkampf.ungueltig
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

enum class GenehmigungsStatus { BEANTRAGT, GENEHMIGT, ABGELEHNT }

data class Genehmigung(val behoerde: String, val aktenzeichen: String?, val status: GenehmigungsStatus, val bis: LocalDate?)

data class Strichliste(val gespraeche: Int = 0, val flyer: Int = 0, val unterstuetzende: Int = 0)

/** Mehrere Handys zählen gleichzeitig, deshalb nur Differenzen schicken */
data class Striche(val gespraeche: Int = 0, val flyer: Int = 0, val unterstuetzende: Int = 0)

@RestController
class InfostandController(private val jdbc: JdbcClient, private val zugriff: AktionZugriff) {

    @GetMapping("/api/aktionen/{id}/genehmigung")
    fun genehmigung(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Genehmigung? {
        zugriff.mitwirkend(id, jwt.personId())
        return genehmigung(id)
    }

    private fun genehmigung(id: UUID): Genehmigung? = jdbc.sql(
        "select behoerde, aktenzeichen, status, bis from aktion.genehmigung where aktion_id = :id"
    )
        .param("id", id)
        .query { rs, _ ->
            Genehmigung(
                rs.getString("behoerde"),
                rs.getString("aktenzeichen"),
                GenehmigungsStatus.valueOf(rs.getString("status")),
                rs.getObject("bis", LocalDate::class.java),
            )
        }
        .optional()
        .orElse(null)

    @PutMapping("/api/aktionen/{id}/genehmigung")
    fun genehmigungSetzen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody g: Genehmigung): Genehmigung? {
        zugriff.leitend(id, jwt.personId())
        if (g.behoerde.length > 200 || (g.aktenzeichen?.length ?: 0) > 100) ungueltig("Text zu lang")
        jdbc.sql(
            """
            insert into aktion.genehmigung (aktion_id, behoerde, aktenzeichen, status, bis) values (:id, :b, :az, :s, :bis)
            on conflict (aktion_id) do update set behoerde = excluded.behoerde, aktenzeichen = excluded.aktenzeichen,
                status = excluded.status, bis = excluded.bis
            """
        )
            .param("id", id)
            .param("b", g.behoerde)
            .param("az", g.aktenzeichen)
            .param("s", g.status.name)
            .param("bis", g.bis)
            .update()
        return genehmigung(id)
    }

    @GetMapping("/api/aktionen/{id}/strichliste")
    fun strichliste(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): Strichliste {
        zugriff.mitwirkend(id, jwt.personId())
        return strichliste(id)
    }

    private fun strichliste(id: UUID): Strichliste = jdbc.sql(
        "select gespraeche, flyer, unterstuetzende from aktion.strichliste where aktion_id = :id"
    )
        .param("id", id)
        .query { rs, _ -> Strichliste(rs.getInt(1), rs.getInt(2), rs.getInt(3)) }
        .optional()
        .orElse(Strichliste())

    @PatchMapping("/api/aktionen/{id}/strichliste")
    fun zaehlen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody s: Striche): Strichliste {
        zugriff.mitwirkend(id, jwt.personId())
        // offline gesammelt kommen schon mal ein paar Dutzend auf einmal, mehr nicht
        if (listOf(s.gespraeche, s.flyer, s.unterstuetzende).any { it !in -MAX_STRICHE..MAX_STRICHE }) ungueltig("zu viele auf einmal")
        jdbc.sql(
            """
            insert into aktion.strichliste (aktion_id, gespraeche, flyer, unterstuetzende)
            values (:id, greatest(:g, 0), greatest(:f, 0), greatest(:u, 0))
            on conflict (aktion_id) do update set
                gespraeche = greatest(aktion.strichliste.gespraeche + :g, 0),
                flyer = greatest(aktion.strichliste.flyer + :f, 0),
                unterstuetzende = greatest(aktion.strichliste.unterstuetzende + :u, 0),
                geaendert = now()
            """
        )
            .param("id", id)
            .param("g", s.gespraeche)
            .param("f", s.flyer)
            .param("u", s.unterstuetzende)
            .update()
        return strichliste(id)
    }

    companion object {
        const val MAX_STRICHE = 500
    }
}
