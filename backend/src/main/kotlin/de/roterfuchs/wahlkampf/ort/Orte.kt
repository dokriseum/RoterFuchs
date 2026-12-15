package de.roterfuchs.wahlkampf.ort

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

enum class OrtTyp { INFOSTAND, VERTEILEN, PLAKAT }

/** nach Uhrzeit der Bewertung in Berlin, ORT-03 */
enum class Tageszeit(val von: Int, val bis: Int) { VORMITTAG(6, 12), NACHMITTAG(12, 17), ABEND(17, 23) }

data class Warnung(val orte: Int, val text: String)

enum class Grund { LAUFKUNDSCHAFT, WETTERSCHUTZ, STROM, KONFLIKTE, GENEHMIGUNG_SCHWIERIG }

data class Bewertung(
    val gliederungId: UUID,
    val name: String,
    val lat: Double,
    val lon: Double,
    val typ: OrtTyp,
    val sterne: Int,
    val gruende: Set<Grund> = emptySet(),
)

data class Ort(val name: String, val lat: Double, val lon: Double, val schnitt: Double, val anzahl: Int, val gruende: List<Grund>)

@Service
class Orte(
    private val jdbc: JdbcClient,
    // ORT-04
    @Value("\${wahlkampf.ort.verfall-monate:24}") private val verfallMonate: Int,
) {

    fun bewerten(b: Bewertung, von: UUID) {
        jdbc.sql(
            """
            insert into ort.bewertung (gliederung_id, name, position, typ, sterne, gruende, von)
            values (:g, :n, st_setsrid(st_makepoint(:lon, :lat), 4326)::geography, :t, :s, :gr::text[], :von)
            """
        )
            .param("g", b.gliederungId)
            .param("n", b.name.trim())
            .param("lat", b.lat)
            .param("lon", b.lon)
            .param("t", b.typ.name)
            .param("s", b.sterne)
            .param("gr", b.gruende.joinToString(",", "{", "}") { it.name })
            .param("von", von)
            .update()
    }

    /** gleicher Name zählt als gleicher Ort, die Position ist der Mittelwert */
    fun beste(gliederungen: Collection<UUID>, typ: OrtTyp, zeit: Tageszeit? = null): List<Ort> {
        if (gliederungen.isEmpty()) return emptyList()
        return jdbc.sql(
            """
            select name, avg(st_y(position::geometry)), avg(st_x(position::geometry)), avg(sterne), count(*),
                   (select array_agg(g order by n desc) from (
                        select g, count(*) n from ort.bewertung b2, unnest(b2.gruende) g
                         where b2.name = b.name and b2.typ = :t and b2.am > now() - make_interval(months => :m)
                         group by g) x)
              from ort.bewertung b
             where gliederung_id in (:g) and typ = :t and am > now() - make_interval(months => :m)
               and extract(hour from am at time zone 'Europe/Berlin') >= :von
               and extract(hour from am at time zone 'Europe/Berlin') < :bis
             group by name
             order by avg(sterne) desc, count(*) desc
            """
        )
            .param("g", gliederungen)
            .param("t", typ.name)
            .param("m", verfallMonate)
            .param("von", zeit?.von ?: 0)
            .param("bis", zeit?.bis ?: 24)
            .query { rs, _ ->
                val gr = (rs.getArray(6)?.array as Array<*>?).orEmpty().map { Grund.valueOf(it as String) }
                Ort(rs.getString(1), rs.getDouble(2), rs.getDouble(3), rs.getDouble(4), rs.getInt(5), gr)
            }
            .list()
    }

    /** ORT-05: nur Anzahl, keine Orte und keine Namen */
    fun warnungen(gliederungen: Collection<UUID>): Warnung? {
        if (gliederungen.isEmpty()) return null
        val n = jdbc.sql(
            """
            select count(*) from (
                select name from ort.bewertung
                 where gliederung_id in (:g) and 'KONFLIKTE' = any(gruende) and am > now() - make_interval(months => :m)
                 group by name having count(*) >= 2
            ) x
            """
        )
            .param("g", gliederungen)
            .param("m", verfallMonate)
            .query(Int::class.java)
            .single()
        if (n == 0) return null
        return Warnung(n, "An $n ${if (n == 1) "Ort wurden" else "Orten wurden"} Teams mehrfach angefeindet. Details nur zusammengefasst.")
    }
}

@RestController
class OrtController(private val orte: Orte, private val konten: Konten) {

    @PostMapping("/api/orte/bewertungen")
    @ResponseStatus(HttpStatus.CREATED)
    fun bewerten(@AuthenticationPrincipal jwt: Jwt, @RequestBody b: Bewertung) {
        konten.pruefen(jwt.personId(), b.gliederungId, *Rolle.AKTIVE)
        if (b.sterne !in 1..5 || b.name.isBlank() || b.name.length > 120) throw ResponseStatusException(HttpStatus.BAD_REQUEST)
        if (b.lat !in -90.0..90.0 || b.lon !in -180.0..180.0) throw ResponseStatusException(HttpStatus.BAD_REQUEST)
        orte.bewerten(b, jwt.personId())
    }

    @GetMapping("/api/orte")
    fun beste(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam gliederung: UUID,
        @RequestParam typ: OrtTyp,
        @RequestParam(required = false) zeit: Tageszeit?,
    ): List<Ort> {
        konten.pruefen(jwt.personId(), gliederung, *Rolle.AKTIVE)
        return orte.beste(konten.gliederungenMitUnterbau(listOf(gliederung)), typ, zeit)
    }

    @GetMapping("/api/orte/warnungen")
    fun warnungen(@AuthenticationPrincipal jwt: Jwt, @RequestParam gliederung: UUID): Warnung? {
        if (!konten.hatRolle(jwt.personId(), gliederung, *Rolle.LEITUNG)) return null
        return orte.warnungen(konten.gliederungenMitUnterbau(listOf(gliederung)))
    }
}
