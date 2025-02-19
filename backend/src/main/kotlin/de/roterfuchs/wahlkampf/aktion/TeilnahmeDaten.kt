package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Auskunft
import de.roterfuchs.wahlkampf.konto.KontoGeloescht
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class TeilnahmeDaten(private val jdbc: JdbcClient) : Auskunft {

    override val bereich = "teilnahmen"

    override fun ueber(person: UUID) = jdbc.sql(
        """
        select a.titel, s.beginn, t.status, t.angemeldet_am
          from aktion.teilnahme t
          join aktion.schicht s on s.id = t.schicht_id
          join aktion.aktion a on a.id = s.aktion_id
         where t.person_id = :p
         order by s.beginn
        """
    )
        .param("p", person)
        .query { rs, _ ->
            mapOf(
                "aktion" to rs.getString(1),
                "beginn" to rs.getTimestamp(2).toInstant(),
                "status" to rs.getString(3),
                "angemeldet" to rs.getTimestamp(4).toInstant(),
            )
        }
        .list()

    @ApplicationModuleListener
    fun geloescht(e: KontoGeloescht) {
        jdbc.sql("delete from aktion.teilnahme where person_id = :p").param("p", e.personId).update()
    }
}
