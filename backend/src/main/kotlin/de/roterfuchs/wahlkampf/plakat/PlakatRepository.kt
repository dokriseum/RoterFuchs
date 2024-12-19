package de.roterfuchs.wahlkampf.plakat

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

sealed interface StatusErgebnis {
    data class Gespeichert(val plakat: Plakat) : StatusErgebnis
    /** Auf dem Server ist schon ein neuerer Stand, z. B. von jemand anderem */
    data class Konflikt(val aktuell: Plakat) : StatusErgebnis
}

@Repository
class PlakatRepository(private val jdbc: JdbcClient) {

    private val spalten = """
        id, nummer, gliederung_id, motiv_id, format, traeger,
        st_y(position::geometry) as lat, st_x(position::geometry) as lon,
        status, gesetzt_am, status_am, gesetzt_von
    """

    fun motive(): List<Motiv> = jdbc.sql("select id, name, beschreibung, ersetzt_durch from plakat.motiv where aktiv order by name")
        .query { rs, _ ->
            Motiv(
                rs.getObject("id", UUID::class.java),
                rs.getString("name"),
                rs.getString("beschreibung"),
                rs.getObject("ersetzt_durch", UUID::class.java),
            )
        }
        .list()

    @Transactional
    fun setzen(p: NeuesPlakat, von: UUID): Plakat {
        val neu = jdbc.sql(
            """
            insert into plakat.plakat (id, gliederung_id, motiv_id, format, traeger, position,
                gesetzt_von, gesetzt_am, status_von, status_am)
            values (:id, :g, :m, :f, :t, st_setsrid(st_makepoint(:lon, :lat), 4326)::geography, :von, :am, :von, :am)
            on conflict (id) do nothing
            """
        )
            .param("id", p.id)
            .param("g", p.gliederungId)
            .param("m", p.motivId)
            .param("f", p.format.name)
            .param("t", p.traeger.name)
            .param("lat", p.lat)
            .param("lon", p.lon)
            .param("von", von)
            .param("am", Timestamp.from(p.gesetztAm))
            .update()
        if (neu > 0) verlauf(p.id, PlakatStatus.HAENGT, von, p.gesetztAm)
        return finde(p.id)!!
    }

    /** Letzter Stand gewinnt, gemessen an der Zeit auf dem Gerät (PER-02). */
    @Transactional
    fun status(id: UUID, aenderung: StatusAenderung, von: UUID, erzwingen: Boolean = false): StatusErgebnis {
        val aktuell = jdbc.sql("select $spalten from plakat.plakat where id = :id for update")
            .param("id", id)
            .query { rs, _ -> plakat(rs) }
            .optional()
            .orElseThrow { NoSuchElementException("Plakat $id") }
        if (!erzwingen && aktuell.statusAm.isAfter(aenderung.am)) {
            return StatusErgebnis.Konflikt(aktuell)
        }
        jdbc.sql("update plakat.plakat set status = :s, status_von = :von, status_am = :am where id = :id")
            .param("s", aenderung.status.name)
            .param("von", von)
            .param("am", Timestamp.from(aenderung.am))
            .param("id", id)
            .update()
        verlauf(id, aenderung.status, von, aenderung.am)
        return StatusErgebnis.Gespeichert(finde(id)!!)
    }

    fun verschieben(id: UUID, lat: Double, lon: Double) {
        jdbc.sql("update plakat.plakat set position = st_setsrid(st_makepoint(:lon, :lat), 4326)::geography where id = :id")
            .param("lat", lat)
            .param("lon", lon)
            .param("id", id)
            .update()
    }

    fun finde(id: UUID): Plakat? = jdbc.sql("select $spalten from plakat.plakat where id = :id")
        .param("id", id)
        .query { rs, _ -> plakat(rs) }
        .optional()
        .orElse(null)

    fun inGliederungen(gliederungen: Set<UUID>, status: Set<PlakatStatus>?, motiv: UUID?, gesetztVor: Instant?): List<Plakat> {
        if (gliederungen.isEmpty()) return emptyList()
        // Filter dynamisch zusammenbauen, die Parameter bleiben trotzdem gebunden
        val wo = mutableListOf("gliederung_id in (:g)")
        if (!status.isNullOrEmpty()) wo += "status in (:status)"
        if (motiv != null) wo += "motiv_id = :motiv"
        if (gesetztVor != null) wo += "gesetzt_am < :vor"
        var q = jdbc.sql("select $spalten from plakat.plakat where ${wo.joinToString(" and ")} order by nummer")
            .param("g", gliederungen)
        if (!status.isNullOrEmpty()) q = q.param("status", status.map { it.name })
        if (motiv != null) q = q.param("motiv", motiv)
        if (gesetztVor != null) q = q.param("vor", Timestamp.from(gesetztVor))
        return q.query { rs, _ -> plakat(rs) }.list()
    }

    private fun verlauf(id: UUID, status: PlakatStatus, von: UUID, am: Instant) {
        jdbc.sql("insert into plakat.verlauf (plakat_id, status, von, am) values (:id, :s, :von, :am)")
            .param("id", id)
            .param("s", status.name)
            .param("von", von)
            .param("am", Timestamp.from(am))
            .update()
    }

    private fun plakat(rs: ResultSet) = Plakat(
        id = rs.getObject("id", UUID::class.java),
        nummer = rs.getLong("nummer"),
        gliederungId = rs.getObject("gliederung_id", UUID::class.java),
        motivId = rs.getObject("motiv_id", UUID::class.java),
        format = Format.valueOf(rs.getString("format")),
        traeger = Traeger.valueOf(rs.getString("traeger")),
        lat = rs.getDouble("lat"),
        lon = rs.getDouble("lon"),
        status = PlakatStatus.valueOf(rs.getString("status")),
        gesetztAm = rs.getTimestamp("gesetzt_am").toInstant(),
        statusAm = rs.getTimestamp("status_am").toInstant(),
        gesetztVon = rs.getObject("gesetzt_von", UUID::class.java),
    )
}
