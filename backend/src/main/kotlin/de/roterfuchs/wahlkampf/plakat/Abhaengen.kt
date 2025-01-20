package de.roterfuchs.wahlkampf.plakat

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.UUID
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AbhaengRoute(
    val wahltag: LocalDate,
    val frist: LocalDate,
    val gesamt: Int,
    val abgehaengt: Int,
    val route: List<Plakat>,
    val laengeMeter: Int,
    val ersterAbstandMeter: Int?,
)

@Service
class Abhaengen(
    private val repo: PlakatRepository,
    @Value("\${wahlkampf.wahltag}") private val wahltag: LocalDate,
    @Value("\${wahlkampf.abhaengen-tage:7}") private val tage: Long,
) {

    /** PLA-07: welche Plakate heute, in welcher Reihenfolge. Ab [lat]/[lon] immer zum nächsten. */
    fun route(gliederungen: Set<UUID>, lat: Double, lon: Double, anzahl: Int = 18): AbhaengRoute {
        val alle = repo.inGliederungen(gliederungen, null, null, null)
        val offen = alle.filter { it.status == PlakatStatus.HAENGT || it.status == PlakatStatus.BESCHAEDIGT }.toMutableList()
        val route = mutableListOf<Plakat>()
        var hier = lat to lon
        var laenge = 0.0
        var erster: Double? = null
        while (offen.isNotEmpty() && route.size < anzahl) {
            val n = offen.minBy { meter(hier.first, hier.second, it.lat, it.lon) }
            val m = meter(hier.first, hier.second, n.lat, n.lon)
            if (erster == null) erster = m else laenge += m
            route += n
            offen -= n
            hier = n.lat to n.lon
        }
        return AbhaengRoute(
            wahltag,
            wahltag.plusDays(tage),
            alle.count { it.status != PlakatStatus.ENTWENDET },
            alle.count { it.status == PlakatStatus.ABGEHAENGT },
            route,
            laenge.toInt(),
            erster?.toInt(),
        )
    }

    companion object {
        fun meter(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 2 * r * asin(sqrt(a))
        }
    }
}
