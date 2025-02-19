package de.roterfuchs.wahlkampf.konto

import org.springframework.context.ApplicationEventPublisher
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/** DS-05: jedes Modul sagt selbst, was es über eine Person gespeichert hat */
interface Auskunft {
    val bereich: String
    fun ueber(person: UUID): Any?
}

data class KontoGeloescht(val personId: UUID)

@Service
class KontoDaten(
    private val jdbc: JdbcClient,
    private val konten: Konten,
    private val auskuenfte: List<Auskunft>,
    private val events: ApplicationEventPublisher,
) {

    fun export(person: UUID): Map<String, Any?> {
        val daten = linkedMapOf<String, Any?>(
            "erstellt" to Instant.now(),
            "person" to jdbc.sql("select id, anzeigename, art, angelegt_am from konto.person where id = :id")
                .param("id", person)
                .query { rs, _ -> mapOf("id" to rs.getObject(1), "name" to rs.getString(2), "art" to rs.getString(3), "angelegt" to rs.getTimestamp(4).toInstant()) }
                .optional()
                .orElse(null),
            "rollen" to konten.rollen(person).map { mapOf("gliederung" to it.gliederung.name, "rolle" to it.rolle) },
        )
        auskuenfte.sortedBy { it.bereich }.forEach { daten[it.bereich] = it.ueber(person) }
        return daten
    }

    /**
     * Löscht hier und schickt ein Event, den Rest räumen die Module selbst ab.
     * TODO Konto in Keycloak bleibt bestehen
     */
    @Transactional
    fun loeschen(person: UUID) {
        jdbc.sql("delete from konto.person where id = :id").param("id", person).update()
        events.publishEvent(KontoGeloescht(person))
    }
}
