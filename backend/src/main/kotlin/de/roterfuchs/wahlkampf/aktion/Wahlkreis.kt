package de.roterfuchs.wahlkampf.aktion

import de.roterfuchs.wahlkampf.konto.Konten
import de.roterfuchs.wahlkampf.konto.Rolle
import de.roterfuchs.wahlkampf.konto.personId
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class Wahlkreis(val gliederungId: UUID, val name: String, val aktionen: List<Aktion>)

/**
 * INF-06. Als Wahlkreis gilt hier die Gliederung, für die jemand die Rolle
 * KANDIDIERENDE hat. Echte Bundestagswahlkreise passen nicht immer auf die
 * Kreisgrenzen, für Lichtenberg geht es.
 */
@RestController
class WahlkreisController(
    private val repo: AktionRepository,
    private val konten: Konten,
    private val jdbc: JdbcClient,
) {

    @GetMapping("/api/aktionen/wahlkreis")
    fun heute(@AuthenticationPrincipal jwt: Jwt): Wahlkreis {
        val p = jwt.personId()
        val g = jdbc.sql("select gliederung_id from konto.rolle where person_id = :p and rolle = :r limit 1")
            .param("p", p)
            .param("r", Rolle.KANDIDIERENDE.name)
            .query(UUID::class.java)
            .optional()
            .orElseThrow { ResponseStatusException(HttpStatus.FORBIDDEN, "Nur für Kandidierende") }

        val tag = LocalDate.now(BERLIN)
        val aktionen = repo.inGliederungen(
            konten.gliederungenMitUnterbau(listOf(g)),
            tag.atStartOfDay(BERLIN).toInstant(),
            tag.plusDays(1).atStartOfDay(BERLIN).toInstant(),
            p,
        )
        val name = konten.gliederung(g)?.name ?: "?"
        return Wahlkreis(g, name.removePrefix("Kreis ").removePrefix("KV "), aktionen)
    }

    private companion object {
        val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")
    }
}
