package de.roterfuchs.wahlkampf.benachrichtigung

import de.roterfuchs.wahlkampf.konto.Auskunft
import de.roterfuchs.wahlkampf.konto.KontoGeloescht
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class EinstellungDaten(private val jdbc: JdbcClient, private val b: Benachrichtigungen) : Auskunft {

    override val bereich = "benachrichtigungen"

    override fun ueber(person: UUID) = mapOf(
        "einstellung" to b.einstellung(person),
        "nachrichten" to jdbc.sql("select count(*) from benachrichtigung.nachricht where person_id = :p").param("p", person).query(Int::class.java).single(),
    )

    @ApplicationModuleListener
    fun geloescht(e: KontoGeloescht) {
        jdbc.sql("delete from benachrichtigung.nachricht where person_id = :p").param("p", e.personId).update()
        jdbc.sql("delete from benachrichtigung.einstellung where person_id = :p").param("p", e.personId).update()
    }
}
