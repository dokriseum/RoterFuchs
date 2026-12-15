package de.roterfuchs.wahlkampf.konto

import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

data class Gliederung(val id: UUID, val name: String, val typ: String, val parentId: UUID?)

data class RollenZuordnung(val gliederung: Gliederung, val rolle: Rolle)

fun Jwt.personId(): UUID = UUID.fromString(subject)

@Service
class Konten(private val jdbc: JdbcClient) {

    fun anmelden(jwt: Jwt) {
        val name = jwt.getClaimAsString("name") ?: jwt.getClaimAsString("preferred_username") ?: "?"
        jdbc.sql(
            """
            insert into konto.person (id, anzeigename) values (:id, :name)
            on conflict (id) do update set anzeigename = excluded.anzeigename
            """
        )
            .param("id", jwt.personId())
            .param("name", name)
            .update()
    }

    fun rollen(personId: UUID): List<RollenZuordnung> = jdbc.sql(
        """
        select g.id, g.name, g.typ, g.parent_id, r.rolle
        from konto.rolle r join konto.gliederung g on g.id = r.gliederung_id
        where r.person_id = :p
        order by g.typ desc, g.name
        """
    )
        .param("p", personId)
        .query { rs, _ ->
            RollenZuordnung(
                Gliederung(
                    rs.getObject("id", UUID::class.java),
                    rs.getString("name"),
                    rs.getString("typ"),
                    rs.getObject("parent_id", UUID::class.java),
                ),
                Rolle.valueOf(rs.getString("rolle")),
            )
        }
        .list()

    /**
     * Rolle gilt auch für alle Gliederungen darunter: Koordination im Kreis darf
     * in jeder Abteilung des Kreises Aktionen anlegen.
     */
    fun hatRolle(personId: UUID, gliederungId: UUID, vararg rollen: Rolle): Boolean = jdbc.sql(
        """
        with recursive oben as (
            select id, parent_id from konto.gliederung where id = :g
            union all
            select g.id, g.parent_id from konto.gliederung g join oben o on g.id = o.parent_id
        )
        select count(*) from konto.rolle r
        where r.person_id = :p and r.gliederung_id in (select id from oben) and r.rolle in (:rollen)
        """
    )
        .param("g", gliederungId)
        .param("p", personId)
        .param("rollen", rollen.map { it.name })
        .query(Int::class.java)
        .single() > 0

    /** 404, wenn es die Sache nicht gibt, sonst 403 ohne passende Rolle */
    fun pruefen(personId: UUID, gliederungId: UUID?, vararg rollen: Rolle) {
        if (gliederungId == null) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (!hatRolle(personId, gliederungId, *rollen)) throw ResponseStatusException(HttpStatus.FORBIDDEN)
    }

    /**
     * Wie [hatRolle], zählt aber auch Rollen darunter: die Kampagne hängt am Kreis,
     * die Leute sind in den Abteilungen.
     */
    fun imBereich(personId: UUID, gliederungId: UUID, vararg rollen: Rolle): Boolean =
        hatRolle(personId, gliederungId, *rollen) || jdbc.sql(
            """
            with recursive unten as (
                select id from konto.gliederung where id = :g
                union
                select g.id from konto.gliederung g join unten u on g.parent_id = u.id
            )
            select count(*) from konto.rolle r
            where r.person_id = :p and r.gliederung_id in (select id from unten) and r.rolle in (:rollen)
            """
        )
            .param("g", gliederungId)
            .param("p", personId)
            .param("rollen", rollen.map { it.name })
            .query(Int::class.java)
            .single() > 0

    /** für parteiweite Termine: irgendwo Mitglied reicht */
    fun istMitglied(personId: UUID): Boolean = jdbc.sql(
        "select count(*) from konto.rolle where person_id = :p and rolle in (:rollen)"
    )
        .param("p", personId)
        .param("rollen", Rolle.MITGLIEDER.map { it.name })
        .query(Int::class.java)
        .single() > 0

    fun gliederungenMitUnterbau(ids: Collection<UUID>): Set<UUID> {
        if (ids.isEmpty()) return emptySet()
        return jdbc.sql(
            """
            with recursive unten as (
                select id from konto.gliederung where id in (:ids)
                union
                select g.id from konto.gliederung g join unten u on g.parent_id = u.id
            )
            select id from unten
            """
        )
            .param("ids", ids)
            .query(UUID::class.java)
            .set()
            .filterNotNull()
            .toSet()
    }

    fun gliederung(id: UUID): Gliederung? = jdbc.sql("select id, name, typ, parent_id from konto.gliederung where id = :id")
        .param("id", id)
        .query { rs, _ ->
            Gliederung(
                rs.getObject("id", UUID::class.java),
                rs.getString("name"),
                rs.getString("typ"),
                rs.getObject("parent_id", UUID::class.java),
            )
        }
        .optional()
        .orElse(null)

    fun anzeigename(id: UUID): String? = jdbc.sql("select anzeigename from konto.person where id = :id")
        .param("id", id)
        .query(String::class.java)
        .optional()
        .orElse(null)

    /** Alle mit Rolle in der Gliederung oder darunter, ohne Gäste */
    fun mitglieder(gliederung: UUID): Set<UUID> = jdbc.sql(
        "select distinct person_id from konto.rolle where gliederung_id in (:g) and rolle <> 'GAST'"
    )
        .param("g", gliederungenMitUnterbau(listOf(gliederung)))
        .query(UUID::class.java)
        .set()
            .filterNotNull()
            .toSet()

    fun rolleGeben(person: UUID, gliederung: UUID, rolle: Rolle, quelle: String = "LOKAL") {
        jdbc.sql(
            "insert into konto.rolle (person_id, gliederung_id, rolle, quelle) values (:p, :g, :r, :q) on conflict do nothing"
        )
            .param("p", person)
            .param("g", gliederung)
            .param("r", rolle.name)
            .param("q", quelle)
            .update()
    }
}
