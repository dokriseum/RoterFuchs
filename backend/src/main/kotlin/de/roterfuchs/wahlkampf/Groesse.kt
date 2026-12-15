package de.roterfuchs.wahlkampf

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Lehnt zu große Anfragen ab, bevor Jackson sie in den Speicher liest.
 * Gebiets-Importe dürfen groß sein, alles andere passt locker in 1 MB.
 */
@Component
class Groesse : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val import = request.requestURI.startsWith("/api/gebiete/")
        val grenze = if (import) 50L * MB else MB
        // ohne Content-Length (chunked) wüssten wir die Größe erst hinterher
        val chunked = request.getHeader("Transfer-Encoding") != null
        if (request.contentLengthLong > grenze || (chunked && !import)) {
            response.status = HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
            return
        }
        chain.doFilter(request, response)
    }

    companion object {
        private const val MB = 1024L * 1024
    }
}
