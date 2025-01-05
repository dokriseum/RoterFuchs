package de.roterfuchs.wahlkampf.gebiet

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

enum class GebietsArt { WAHLKREIS, STIMMBEZIRK, ABTEILUNG, ROUTE }

data class Gebiet(
    val id: UUID,
    val gliederungId: UUID?,
    val art: GebietsArt,
    val schluessel: String?,
    val name: String,
    val gueltigVon: LocalDate,
    val gueltigBis: LocalDate?,
    val geometrie: JsonNode,
)

enum class Aenderung { NEU, WEG, GEAENDERT, GLEICH }

data class Differenz(val schluessel: String, val name: String, val aenderung: Aenderung, val flaecheAltQm: Double?, val flaecheNeuQm: Double?, val geaendertQm: Double?)

data class Ueberschneidung(val id: UUID, val name: String, val art: GebietsArt, val gliederungId: UUID?, val anteil: Double)

data class ImportErgebnis(val neu: Int, val beendet: Int, val fehler: List<String>)

@Service
class Gebiete(private val jdbc: JdbcClient, private val mapper: ObjectMapper) {

    /**
     * GEB-01/02: Import einer FeatureCollection (z.B. Stimmbezirke vom Wahlamt).
     * Gibt es schon ein gültiges Gebiet mit gleichem Schlüssel, endet es am Tag vor [ab].
     * Alte Stände bleiben, damit man vergleichen kann.
     */
    @Transactional
    fun importieren(
        geojson: JsonNode,
        art: GebietsArt,
        ab: LocalDate,
        quelle: String?,
        schluesselFeld: String = "schluessel",
        nameFeld: String = "name",
        gliederung: UUID? = null,
    ): ImportErgebnis {
        var neu = 0
        var beendet = 0
        val fehler = mutableListOf<String>()
        geojson.path("features").forEachIndexed { i, f ->
            val props = f.path("properties")
            val schluessel = props.path(schluesselFeld).asText(null)
            val name = props.path(nameFeld).asText(null) ?: schluessel ?: "Gebiet ${i + 1}"
            val geo = f.path("geometry")
            if (geo.isMissingNode || geo.isNull) {
                fehler += "Feature ${i + 1}: keine Geometrie"
                return@forEachIndexed
            }
            if (schluessel != null) {
                beendet += jdbc.sql(
                    """
                    update gebiet.gebiet set gueltig_bis = :bis
                    where art = :art and schluessel = :s and gueltig_von < :ab and (gueltig_bis is null or gueltig_bis >= :ab)
                    """
                )
                    .param("bis", ab.minusDays(1))
                    .param("art", art.name)
                    .param("s", schluessel)
                    .param("ab", ab)
                    .update()
            }
            // ST_Multi, weil die Wahlämter mal Polygon, mal MultiPolygon liefern
            jdbc.sql(
                """
                insert into gebiet.gebiet (gliederung_id, art, schluessel, name, flaeche, gueltig_von, quelle)
                values (:g, :art, :s, :n, st_multi(st_makevalid(st_setsrid(st_geomfromgeojson(:geo), 4326)))::geography, :ab, :q)
                """
            )
                .param("g", gliederung)
                .param("art", art.name)
                .param("s", schluessel)
                .param("n", name)
                .param("geo", mapper.writeValueAsString(geo))
                .param("ab", ab)
                .param("q", quelle)
                .update()
            neu++
        }
        return ImportErgebnis(neu, beendet, fehler)
    }

    fun gueltig(art: GebietsArt, stichtag: LocalDate = LocalDate.now(), gliederung: UUID? = null): List<Gebiet> = jdbc.sql(
        """
        select id, gliederung_id, art, schluessel, name, gueltig_von, gueltig_bis, st_asgeojson(flaeche, 6) as geo
        from gebiet.gebiet
        where art = :art and gueltig_von <= :tag and (gueltig_bis is null or gueltig_bis >= :tag)
          and (cast(:g as uuid) is null or gliederung_id = :g)
        order by schluessel, name
        """
    )
        .param("art", art.name)
        .param("tag", stichtag)
        .param("g", gliederung)
        .query { rs, _ ->
            Gebiet(
                rs.getObject("id", UUID::class.java),
                rs.getObject("gliederung_id", UUID::class.java),
                GebietsArt.valueOf(rs.getString("art")),
                rs.getString("schluessel"),
                rs.getString("name"),
                rs.getObject("gueltig_von", LocalDate::class.java),
                rs.getObject("gueltig_bis", LocalDate::class.java),
                mapper.readTree(rs.getString("geo")),
            )
        }
        .list()

    fun alsFeatureCollection(gebiete: List<Gebiet>): Map<String, Any> = mapOf(
        "type" to "FeatureCollection",
        "features" to gebiete.map { g ->
            mapOf(
                "type" to "Feature",
                "id" to g.id,
                "geometry" to g.geometrie,
                "properties" to mapOf(
                    "name" to g.name,
                    "schluessel" to g.schluessel,
                    "art" to g.art,
                    "gueltigVon" to g.gueltigVon,
                    "gueltigBis" to g.gueltigBis,
                ),
            )
        },
    )

    /** GEB-03: was hat sich zwischen zwei Stichtagen geändert? Vergleich über den Schlüssel. */
    fun differenz(art: GebietsArt, alt: LocalDate, neu: LocalDate): List<Differenz> = jdbc.sql(
        """
        with a as (
            select schluessel, name, flaeche from gebiet.gebiet
            where art = :art and schluessel is not null and gueltig_von <= :alt and (gueltig_bis is null or gueltig_bis >= :alt)
        ), n as (
            select schluessel, name, flaeche from gebiet.gebiet
            where art = :art and schluessel is not null and gueltig_von <= :neu and (gueltig_bis is null or gueltig_bis >= :neu)
        )
        select coalesce(n.schluessel, a.schluessel) as schluessel,
               coalesce(n.name, a.name) as name,
               st_area(a.flaeche) as alt_qm,
               st_area(n.flaeche) as neu_qm,
               case when a.flaeche is not null and n.flaeche is not null
                   then st_area(st_symdifference(a.flaeche::geometry, n.flaeche::geometry)::geography) end as diff_qm
        from a full join n on a.schluessel = n.schluessel
        order by 1
        """
    )
        .param("art", art.name)
        .param("alt", alt)
        .param("neu", neu)
        .query { rs, _ ->
            val altQm = rs.getObject("alt_qm") as Double?
            val neuQm = rs.getObject("neu_qm") as Double?
            val diff = rs.getObject("diff_qm") as Double?
            val aenderung = when {
                altQm == null -> Aenderung.NEU
                neuQm == null -> Aenderung.WEG
                diff != null && diff > 1.0 -> Aenderung.GEAENDERT // 1 qm Toleranz wegen Rundung beim Export
                else -> Aenderung.GLEICH
            }
            Differenz(rs.getString("schluessel"), rs.getString("name"), aenderung, altQm, neuQm, diff)
        }
        .list()

    /** GEB-04: welche Gebiete der Art [mit] überschneiden sich mit diesem, und zu welchem Anteil */
    fun verschneidung(id: UUID, mit: GebietsArt, stichtag: LocalDate = LocalDate.now()): List<Ueberschneidung> = jdbc.sql(
        """
        select o.id, o.name, o.art, o.gliederung_id,
               st_area(st_intersection(g.flaeche::geometry, o.flaeche::geometry)::geography) / nullif(st_area(g.flaeche), 0) as anteil
        from gebiet.gebiet g
        join gebiet.gebiet o on o.art = :mit and o.id <> g.id and st_intersects(g.flaeche, o.flaeche)
        where g.id = :id and o.gueltig_von <= :tag and (o.gueltig_bis is null or o.gueltig_bis >= :tag)
        order by anteil desc
        """
    )
        .param("id", id)
        .param("mit", mit.name)
        .param("tag", stichtag)
        .query { rs, _ ->
            Ueberschneidung(
                rs.getObject("id", UUID::class.java),
                rs.getString("name"),
                GebietsArt.valueOf(rs.getString("art")),
                rs.getObject("gliederung_id", UUID::class.java),
                rs.getDouble("anteil"),
            )
        }
        .list()
        .filter { it.anteil > 0.001 } // nur berührende Kanten zählen nicht
}
