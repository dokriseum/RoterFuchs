package de.roterfuchs.wahlkampf.aktion

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class Teilnahmen(private val jdbc: JdbcClient) {

    @Transactional
    fun anmelden(schicht: UUID, person: UUID): TeilnahmeStatus {
        // Zeile sperren, sonst können sich zwei gleichzeitig auf den letzten Platz anmelden
        val plaetze = jdbc.sql("select plaetze from aktion.schicht where id = :s for update")
            .param("s", schicht)
            .query(Int::class.java)
            .single()
        val belegt = jdbc.sql("select count(*) from aktion.teilnahme where schicht_id = :s and status = 'ANGEMELDET'")
            .param("s", schicht)
            .query(Int::class.java)
            .single()
        val status = if (belegt < plaetze) TeilnahmeStatus.ANGEMELDET else TeilnahmeStatus.WARTELISTE
        jdbc.sql(
            """
            insert into aktion.teilnahme (schicht_id, person_id, status) values (:s, :p, :st)
            on conflict (schicht_id, person_id) do nothing
            """
        )
            .param("s", schicht)
            .param("p", person)
            .param("st", status.name)
            .update()
        return status
    }

    @Transactional
    fun abmelden(schicht: UUID, person: UUID) {
        jdbc.sql("select id from aktion.schicht where id = :s for update").param("s", schicht).query().singleRow()
        val warAngemeldet = jdbc.sql(
            "delete from aktion.teilnahme where schicht_id = :s and person_id = :p and status = 'ANGEMELDET'"
        )
            .param("s", schicht)
            .param("p", person)
            .update() > 0
        jdbc.sql("delete from aktion.teilnahme where schicht_id = :s and person_id = :p")
            .param("s", schicht)
            .param("p", person)
            .update()

        if (warAngemeldet) {
            jdbc.sql(
                """
                update aktion.teilnahme set status = 'ANGEMELDET'
                where (schicht_id, person_id) = (
                    select schicht_id, person_id from aktion.teilnahme
                    where schicht_id = :s and status = 'WARTELISTE'
                    order by angemeldet_am limit 1
                )
                """
            )
                .param("s", schicht)
                .update()
            // TODO Nachrücker benachrichtigen
        }
    }
}
