package de.roterfuchs.wahlkampf.aktion

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

@Repository
class AktionRepository(private val jdbc: JdbcClient) {

    private val spalten = """
        a.id, a.gliederung_id, a.typ, a.titel, a.ort_text,
        st_y(a.ort::geometry) as lat, st_x(a.ort::geometry) as lon,
        a.beginn, a.ende, a.treffpunkt, a.personen_benoetigt, a.material,
        a.ansprechperson_id, a.sichtbarkeit, a.spontan, a.serie_id
    """

    @Transactional
    fun anlegen(neu: NeueAktion, von: UUID, serie: UUID? = null): UUID {
        val id = UUID.randomUUID()
        jdbc.sql(
            """
            insert into aktion.aktion (id, gliederung_id, typ, titel, ort_text, ort, beginn, ende, treffpunkt,
                personen_benoetigt, material, ansprechperson_id, sichtbarkeit, angelegt_von, spontan, serie_id)
            values (:id, :g, :typ, :titel, :ortText,
                case when cast(:lat as float8) is null then null
                    else st_setsrid(st_makepoint(:lon, :lat), 4326)::geography end,
                :beginn, :ende, :treffpunkt, :personen, :material, :ansprech, :sicht, :von, :spontan, :serie)
            """
        )
            .param("id", id)
            .param("g", neu.gliederungId)
            .param("typ", neu.typ.name)
            .param("titel", neu.titel)
            .param("ortText", neu.ortText)
            .param("lat", neu.ort?.lat)
            .param("lon", neu.ort?.lon)
            .param("beginn", Timestamp.from(neu.beginn))
            .param("ende", Timestamp.from(neu.ende))
            .param("treffpunkt", neu.treffpunkt)
            .param("personen", neu.personenBenoetigt)
            .param("material", neu.material)
            .param("ansprech", neu.ansprechpersonId)
            .param("sicht", neu.sichtbarkeit.name)
            .param("von", von)
            .param("spontan", neu.spontan)
            .param("serie", serie)
            .update()

        // ohne Schichten gibt es genau eine über die ganze Aktion
        val schichten = neu.schichten.ifEmpty {
            listOf(NeueSchicht(neu.beginn, neu.ende, neu.personenBenoetigt ?: 2))
        }
        for (s in schichten) {
            jdbc.sql("insert into aktion.schicht (aktion_id, beginn, ende, plaetze) values (:a, :b, :e, :p)")
                .param("a", id)
                .param("b", Timestamp.from(s.beginn))
                .param("e", Timestamp.from(s.ende))
                .param("p", s.plaetze)
                .update()
        }
        return id
    }

    fun finde(id: UUID, person: UUID? = null): Aktion? = jdbc.sql("select $spalten from aktion.aktion a where a.id = :id")
        .param("id", id)
        .query { rs, _ -> aktion(rs) }
        .optional()
        .map { it.copy(schichten = schichten(id, person)) }
        .orElse(null)

    fun inGliederungen(gliederungen: Set<UUID>, von: Instant, bis: Instant, person: UUID? = null): List<Aktion> {
        if (gliederungen.isEmpty()) return emptyList()
        val liste = jdbc.sql(
            """
            select $spalten from aktion.aktion a
            where a.gliederung_id in (:g) and a.ende >= :von and a.beginn < :bis
            order by a.beginn
            """
        )
            .param("g", gliederungen)
            .param("von", Timestamp.from(von))
            .param("bis", Timestamp.from(bis))
            .query { rs, _ -> aktion(rs) }
            .list()
        return liste.map { it.copy(schichten = schichten(it.id, person)) }
    }

    /** Löscht die Termine der Serie ab dem Zeitpunkt. Anmeldungen gehen per cascade mit weg. */
    fun serieAbsagen(serie: UUID, ab: Instant): Int = jdbc.sql(
        "delete from aktion.aktion where serie_id = :s and beginn >= :ab"
    )
        .param("s", serie)
        .param("ab", Timestamp.from(ab))
        .update()

    fun gliederungDerSerie(serie: UUID): UUID? = jdbc.sql("select gliederung_id from aktion.aktion where serie_id = :s limit 1")
        .param("s", serie)
        .query(UUID::class.java)
        .optional()
        .orElse(null)

    fun vonPerson(person: UUID): List<Aktion> = jdbc.sql(
        """
        select distinct $spalten from aktion.aktion a
        join aktion.schicht s on s.aktion_id = a.id
        join aktion.teilnahme t on t.schicht_id = s.id
        where t.person_id = :p and a.ende > now() - interval '30 days'
        order by a.beginn
        """
    )
        .param("p", person)
        .query { rs, _ -> aktion(rs) }
        .list()

    private fun schichten(aktionId: UUID, person: UUID?): List<Schicht> = jdbc.sql(
        """
        select s.id, s.beginn, s.ende, s.plaetze,
            (select count(*) from aktion.teilnahme t where t.schicht_id = s.id and t.status = 'ANGEMELDET') as angemeldet,
            (select count(*) from aktion.teilnahme t where t.schicht_id = s.id and t.status = 'WARTELISTE') as warteliste,
            (select t.status from aktion.teilnahme t where t.schicht_id = s.id and t.person_id = :p) as mein_status
        from aktion.schicht s where s.aktion_id = :a order by s.beginn
        """
    )
        .param("a", aktionId)
        .param("p", person)
        .query { rs, _ ->
            Schicht(
                rs.getObject("id", UUID::class.java),
                rs.getTimestamp("beginn").toInstant(),
                rs.getTimestamp("ende").toInstant(),
                rs.getInt("plaetze"),
                rs.getInt("angemeldet"),
                rs.getInt("warteliste"),
                rs.getString("mein_status")?.let { TeilnahmeStatus.valueOf(it) },
            )
        }
        .list()

    private fun aktion(rs: ResultSet): Aktion {
        val lat = rs.getDouble("lat")
        val ort = if (rs.wasNull()) null else Ort(lat, rs.getDouble("lon"))
        return Aktion(
            id = rs.getObject("id", UUID::class.java),
            gliederungId = rs.getObject("gliederung_id", UUID::class.java),
            typ = AktionsTyp.valueOf(rs.getString("typ")),
            titel = rs.getString("titel"),
            ortText = rs.getString("ort_text"),
            ort = ort,
            beginn = rs.getTimestamp("beginn").toInstant(),
            ende = rs.getTimestamp("ende").toInstant(),
            treffpunkt = rs.getString("treffpunkt"),
            personenBenoetigt = rs.getObject("personen_benoetigt") as Int?,
            material = rs.getString("material"),
            ansprechpersonId = rs.getObject("ansprechperson_id", UUID::class.java),
            sichtbarkeit = Sichtbarkeit.valueOf(rs.getString("sichtbarkeit")),
            spontan = rs.getBoolean("spontan"),
            serieId = rs.getObject("serie_id", UUID::class.java),
        )
    }
}
