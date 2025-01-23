package de.roterfuchs.wahlkampf.plakat

import de.roterfuchs.wahlkampf.konto.Konten
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.UUID

data class Kontingent(val gliederung: String, val art: String, val genutzt: Int, val genehmigt: Int)

data class Motivtausch(val alt: String, val neu: String, val ab: LocalDate, val betroffen: Int)

data class Uebersicht(
    val bestellt: Int,
    val haengen: Int,
    val uebrig: Int,
    val kontingente: List<Kontingent>,
    val motivtausch: List<Motivtausch>,
)

@Service
class PlakatUebersicht(private val jdbc: JdbcClient, private val konten: Konten) {

    fun fuer(gliederung: UUID): Uebersicht {
        val unten = konten.gliederungenMitUnterbau(listOf(gliederung))
        val bestellt = jdbc.sql("select coalesce(sum(bestellt), 0) from plakat.material where gliederung_id in (:g)")
            .param("g", unten).query(Int::class.java).single()
        val haengen = jdbc.sql("select count(*) from plakat.plakat where gliederung_id in (:g) and status in ('HAENGT', 'BESCHAEDIGT')")
            .param("g", unten).query(Int::class.java).single()

        // PLA-08: das Kontingent hängt am Bezirk, also an der Gliederung darüber
        val oben = generateSequence(konten.gliederung(gliederung)) { it.parentId?.let(konten::gliederung) }.toList()
        val kontingente = oben.flatMap { g ->
            jdbc.sql("select art, genehmigt from plakat.kontingent where gliederung_id = :g order by art desc")
                .param("g", g.id)
                .query { rs, _ ->
                    val art = rs.getString("art")
                    val genutzt = jdbc.sql(
                        """
                        select count(*) from plakat.plakat
                        where gliederung_id in (:u) and status in ('HAENGT', 'BESCHAEDIGT')
                          and (format = 'GROSSFLAECHE') = :gross
                        """
                    )
                        .param("u", konten.gliederungenMitUnterbau(listOf(g.id)))
                        .param("gross", art == "GROSSFLAECHE")
                        .query(Int::class.java)
                        .single()
                    Kontingent(g.name.removePrefix("Kreis "), art, genutzt, rs.getInt("genehmigt"))
                }
                .list()
        }

        val tausch = jdbc.sql(
            """
            select a.name as alt, n.name as neu, a.tausch_ab,
                (select count(*) from plakat.plakat p where p.motiv_id = a.id and p.gliederung_id in (:g) and p.status = 'HAENGT') as betroffen
            from plakat.motiv a join plakat.motiv n on n.id = a.ersetzt_durch
            where a.tausch_ab is not null
            """
        )
            .param("g", unten)
            .query { rs, _ -> Motivtausch(rs.getString("alt"), rs.getString("neu"), rs.getObject("tausch_ab", LocalDate::class.java), rs.getInt("betroffen")) }
            .list()

        return Uebersicht(bestellt, haengen, (bestellt - haengen).coerceAtLeast(0), kontingente, tausch)
    }
}
