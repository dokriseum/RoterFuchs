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
}
