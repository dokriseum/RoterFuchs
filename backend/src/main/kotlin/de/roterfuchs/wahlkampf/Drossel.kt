package de.roterfuchs.wahlkampf

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Begrenzt Anfragen ohne Konto je IP. Ohne das kann jemand Gastanmeldungen in
 * Massen anlegen oder die kurzen Links der Anliegen durchprobieren.
 *
 * Hinter einem Reverse Proxy muss server.forward-headers-strategy gesetzt sein,
 * sonst haben alle dieselbe IP und teilen sich das Kontingent.
 */
@Component
class Drossel(
    @Value("\${wahlkampf.drossel.oeffentlich:60}") private val proMinute: Int,
    @Value("\${wahlkampf.drossel.anmeldung:5}") private val anmeldungen: Int,
) : OncePerRequestFilter() {

    private class Fenster(val start: Instant, val zaehler: AtomicInteger = AtomicInteger())

    private val fenster = ConcurrentHashMap<String, Fenster>()

    override fun shouldNotFilter(request: HttpServletRequest) = !request.requestURI.startsWith("/api/oeffentlich/")

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val ip = request.remoteAddr
        val schreibend = request.method != "GET"
        val ok = zulassen("$ip:alle", proMinute, MINUTE) &&
            (!schreibend || zulassen("$ip:schreiben", anmeldungen, ZEHN_MINUTEN))
        if (!ok) {
            response.status = HttpStatus.TOO_MANY_REQUESTS.value()
            response.setHeader("Retry-After", "60")
            return
        }
        chain.doFilter(request, response)
    }

    private fun zulassen(schluessel: String, grenze: Int, dauer: Duration): Boolean {
        val jetzt = Instant.now()
        val f = fenster.compute(schluessel) { _, alt ->
            if (alt == null || alt.start.plus(dauer).isBefore(jetzt)) Fenster(jetzt) else alt
        }!!
        return f.zaehler.incrementAndGet() <= grenze
    }

    @Scheduled(fixedDelay = 600_000)
    fun aufraeumen() {
        val grenze = Instant.now().minus(ZEHN_MINUTEN)
        fenster.entries.removeIf { it.value.start.isBefore(grenze) }
    }

    companion object {
        private val MINUTE = Duration.ofMinutes(1)
        private val ZEHN_MINUTEN = Duration.ofMinutes(10)
    }
}
