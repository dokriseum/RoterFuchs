package de.roterfuchs.wahlkampf.material

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

data class Ausgeliehen(val id: UUID, val personId: UUID, val name: String, val aktionId: UUID?, val anzahl: Int, val bis: Instant?)

data class Gegenstand(
    val id: UUID,
    val name: String,
    val art: String,
    val anzahl: Int,
    val frei: Int,
    val knapp: Boolean,
    val lagerort: String?,
    val ausgeliehen: List<Ausgeliehen>,
)

data class Ausleihen(val aktionId: UUID? = null, val anzahl: Int = 1, val bis: Instant? = null)

@RestController
class MaterialController(private val jdbc: JdbcClient, private val konten: Konten) {

    @GetMapping("/api/material")
    fun liste(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): List<Gegenstand> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.AKTIVE)
        val offen = jdbc.sql(
            """
            select a.id, a.gegenstand_id, a.person_id, p.anzeigename, a.aktion_id, a.anzahl, a.bis
            from material.ausleihe a join konto.person p on p.id = a.person_id
            join material.gegenstand g on g.id = a.gegenstand_id
            where a.zurueck_am is null and g.gliederung_id = :g
            """
        )
            .param("g", gliederung)
            .query { rs, _ ->
                rs.getObject("gegenstand_id", UUID::class.java) to Ausgeliehen(
                    rs.getObject("id", UUID::class.java),
                    rs.getObject("person_id", UUID::class.java),
                    rs.getString("anzeigename"),
                    rs.getObject("aktion_id", UUID::class.java),
                    rs.getInt("anzahl"),
                    rs.getTimestamp("bis")?.toInstant(),
                )
            }
            .list()
            .groupBy({ it.first }, { it.second })
        return jdbc.sql("select id, name, art, anzahl, knapp_ab, lagerort from material.gegenstand where gliederung_id = :g order by art, name")
            .param("g", gliederung)
            .query { rs, _ ->
                val id = rs.getObject("id", UUID::class.java)
                val anzahl = rs.getInt("anzahl")
                val weg = offen[id].orEmpty()
                val art = rs.getString("art")
                Gegenstand(
                    id,
                    rs.getString("name"),
                    art,
                    anzahl,
                    if (art == "LEIHEN") anzahl - weg.sumOf { it.anzahl } else anzahl,
                    rs.getObject("knapp_ab") != null && anzahl < rs.getInt("knapp_ab"),
                    rs.getString("lagerort"),
                    weg,
                )
            }
            .list()
    }

    /** nur, was aus dem Lager der eigenen Gliederungen kommt */
    @GetMapping("/api/aktionen/{id}/material")
    fun zurAktion(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): List<Ausgeliehen> {
        val p = jwt.personId()
        val erlaubt = mutableMapOf<UUID, Boolean>()
        return jdbc.sql(
            """
            select a.id, a.person_id, g.name, g.gliederung_id, a.aktion_id, a.anzahl, a.bis
            from material.ausleihe a join material.gegenstand g on g.id = a.gegenstand_id
            where a.aktion_id = :a and a.zurueck_am is null
            """
        )
            .param("a", id)
            // hier ist name der Gegenstand, nicht die Person
            .query { rs, _ ->
                rs.getObject("gliederung_id", UUID::class.java) to Ausgeliehen(
                    rs.getObject("id", UUID::class.java),
                    rs.getObject("person_id", UUID::class.java),
                    rs.getString("name"),
                    rs.getObject("aktion_id", UUID::class.java),
                    rs.getInt("anzahl"),
                    rs.getTimestamp("bis")?.toInstant(),
                )
            }
            .list()
            .filter { (g, _) -> erlaubt.getOrPut(g) { konten.hatRolle(p, g, *Rolle.AKTIVE) } }
            .map { it.second }
    }

    @PostMapping("/api/material/{id}/ausleihen")
    @Transactional
    fun ausleihen(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody a: Ausleihen) {
        if (a.anzahl !in 1..MAX_AUF_EINMAL) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Anzahl 1 bis $MAX_AUF_EINMAL")
        val (art, anzahl, gliederung) = jdbc.sql("select art, anzahl, gliederung_id from material.gegenstand where id = :id for update")
            .param("id", id)
            .query { rs, _ -> Triple(rs.getString(1), rs.getInt(2), rs.getObject(3, UUID::class.java)) }
            .optional()
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND) }
        konten.pruefen(jwt.personId(), gliederung, *Rolle.AKTIVE)
        if (art == "VERBRAUCH") {
            // Flyer gibt man nicht zurück, also direkt vom Bestand abziehen
            jdbc.sql("update material.gegenstand set anzahl = greatest(anzahl - :n, 0) where id = :id")
                .param("n", a.anzahl).param("id", id).update()
        } else {
            val weg = jdbc.sql("select coalesce(sum(anzahl), 0) from material.ausleihe where gegenstand_id = :id and zurueck_am is null")
                .param("id", id).query(Int::class.java).single()
            if (weg + a.anzahl > anzahl) throw ResponseStatusException(HttpStatus.CONFLICT, "nichts mehr frei")
        }
        jdbc.sql("insert into material.ausleihe (gegenstand_id, person_id, aktion_id, anzahl, bis, zurueck_am) values (:g, :p, :a, :n, :bis, :z)")
            .param("g", id)
            .param("p", jwt.personId())
            .param("a", a.aktionId)
            .param("n", a.anzahl)
            .param("bis", a.bis?.let(Timestamp::from))
            .param("z", if (art == "VERBRAUCH") Timestamp.from(Instant.now()) else null)
            .update()
    }

    @PostMapping("/api/material/ausleihe/{id}/zurueck")
    fun zurueck(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID) {
        // jede aus der Gliederung darf zurückbuchen, kommt im Lager ja auch vor
        val g = jdbc.sql(
            "select g.gliederung_id from material.ausleihe a join material.gegenstand g on g.id = a.gegenstand_id where a.id = :id"
        )
            .param("id", id)
            .query(UUID::class.java)
            .optional()
            .orElse(null)
        konten.pruefen(jwt.personId(), g, *Rolle.AKTIVE)
        jdbc.sql("update material.ausleihe set zurueck_am = now() where id = :id and zurueck_am is null").param("id", id).update()
    }
}

private const val MAX_AUF_EINMAL = 10_000
