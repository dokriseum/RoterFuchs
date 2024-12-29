package de.roterfuchs.wahlkampf.benachrichtigung

import de.roterfuchs.wahlkampf.aktion.AktionsTyp
import de.roterfuchs.wahlkampf.aktion.SpontanaktionGestartet
import de.roterfuchs.wahlkampf.konto.Konten
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Service
import java.sql.Timestamp
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.UUID

data class Einstellung(val spontan: Boolean = false, val abends: Boolean = false, val lat: Double? = null, val lon: Double? = null)

data class Nachricht(val id: UUID, val titel: String, val text: String, val aktionId: UUID?, val erstellt: Instant)

data class Reichweite(val umkreis: Int, val abteilung: Int, val ruhezeit: Boolean, val umkreisAbends: Int, val abteilungAbends: Int)

private val uhr = DateTimeFormatter.ofPattern("HH:mm").withZone(Ruhezeit.berlin)

@Service
class Benachrichtigungen(private val jdbc: JdbcClient, private val konten: Konten) {

    @ApplicationModuleListener
    fun spontan(e: SpontanaktionGestartet) {
        val jetzt = Instant.now()
        val empfaenger = empfaenger(e.gliederungId, e.ort.lat, e.ort.lon, e.umkreisMeter, e.ganzeAbteilung) - e.von
        val was = when (e.typ) {
            AktionsTyp.PLAKATE -> "Plakatieren"
            AktionsTyp.VERTEILEN -> "Verteilen"
            AktionsTyp.INFOSTAND -> "Infostand"
            AktionsTyp.HAUSTUER -> "Haustür"
            AktionsTyp.VERANSTALTUNG -> "Veranstaltung"
        }
        for ((person, abends) in empfaenger) {
            neu(
                person,
                "Spontan: $was",
                "Ab ${uhr.format(e.beginn)} in deiner Nähe. Hast du Zeit?",
                e.aktionId,
                if (abends) jetzt else Ruhezeit.ende(jetzt),
            )
        }
    }

    // Person -> will auch abends Nachrichten
    private fun empfaenger(g: UUID, lat: Double, lon: Double, umkreis: Int?, abteilung: Boolean): Map<UUID, Boolean> {
        val mitglieder = konten.mitglieder(g)
        if (mitglieder.isEmpty()) return emptyMap()
        val einst = jdbc.sql(
            """
            select person_id, abends,
                wohnort is not null and st_dwithin(wohnort, st_setsrid(st_makepoint(:lon, :lat), 4326)::geography, :m) as nah
            from benachrichtigung.einstellung where spontan and person_id in (:p)
            """
        )
            .param("lat", lat)
            .param("lon", lon)
            .param("m", umkreis ?: 0)
            .param("p", mitglieder)
            .query { rs, _ -> Triple(rs.getObject("person_id", UUID::class.java), rs.getBoolean("abends"), rs.getBoolean("nah")) }
            .list()
        val abends = einst.associate { it.first to it.second }
        return if (abteilung) {
            mitglieder.associateWith { abends[it] ?: false }
        } else if (umkreis != null) {
            einst.filter { it.third }.associate { it.first to it.second }
        } else {
            emptyMap()
        }
    }

    fun reichweite(g: UUID, lat: Double, lon: Double, jetzt: Instant = Instant.now()): Reichweite {
        val u = empfaenger(g, lat, lon, 2000, false)
        val a = empfaenger(g, lat, lon, null, true)
        return Reichweite(u.size, a.size, Ruhezeit.jetzt(jetzt), u.count { it.value }, a.count { it.value })
    }

    fun neu(person: UUID, titel: String, text: String, aktion: UUID?, ab: Instant) {
        jdbc.sql(
            """
            insert into benachrichtigung.nachricht (person_id, titel, text, aktion_id, zustellen_ab)
            values (:p, :t, :x, :a, :ab)
            """
        )
            .param("p", person)
            .param("t", titel)
            .param("x", text)
            .param("a", aktion)
            .param("ab", Timestamp.from(ab))
            .update()
    }

    fun neue(person: UUID): List<Nachricht> = jdbc.sql(
        """
        select id, titel, text, aktion_id, erstellt from benachrichtigung.nachricht
        where person_id = :p and gelesen_am is null and zustellen_ab <= now()
        order by erstellt
        """
    )
        .param("p", person)
        .query { rs, _ ->
            Nachricht(
                rs.getObject("id", UUID::class.java),
                rs.getString("titel"),
                rs.getString("text"),
                rs.getObject("aktion_id", UUID::class.java),
                rs.getTimestamp("erstellt").toInstant(),
            )
        }
        .list()

    fun gelesen(person: UUID, id: UUID) {
        jdbc.sql("update benachrichtigung.nachricht set gelesen_am = now() where id = :id and person_id = :p")
            .param("id", id)
            .param("p", person)
            .update()
    }

    fun einstellung(person: UUID): Einstellung = jdbc.sql(
        """
        select spontan, abends, st_y(wohnort::geometry) as lat, st_x(wohnort::geometry) as lon
        from benachrichtigung.einstellung where person_id = :p
        """
    )
        .param("p", person)
        .query { rs, _ ->
            Einstellung(rs.getBoolean("spontan"), rs.getBoolean("abends"), rs.getObject("lat") as Double?, rs.getObject("lon") as Double?)
        }
        .optional()
        .orElse(Einstellung())

    fun speichern(person: UUID, e: Einstellung) {
        jdbc.sql(
            """
            insert into benachrichtigung.einstellung (person_id, spontan, abends, wohnort)
            values (:p, :s, :a, case when cast(:lat as float8) is null then null
                else st_setsrid(st_makepoint(:lon, :lat), 4326)::geography end)
            on conflict (person_id) do update
                set spontan = excluded.spontan, abends = excluded.abends, wohnort = excluded.wohnort
            """
        )
            .param("p", person)
            .param("s", e.spontan)
            .param("a", e.abends)
            .param("lat", e.lat)
            .param("lon", e.lon)
            .update()
    }
}
