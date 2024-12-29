package de.roterfuchs.wahlkampf.benachrichtigung

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** AKT-08: zwischen 21 und 8 Uhr keine Hinweise, außer jemand will das ausdrücklich */
object Ruhezeit {
    val berlin: ZoneId = ZoneId.of("Europe/Berlin")
    val von: LocalTime = LocalTime.of(21, 0)
    val bis: LocalTime = LocalTime.of(8, 0)

    fun jetzt(t: Instant): Boolean {
        val uhr = t.atZone(berlin).toLocalTime()
        return uhr >= von || uhr < bis
    }

    fun ende(t: Instant): Instant {
        if (!jetzt(t)) return t
        val z = t.atZone(berlin)
        val tag = if (z.toLocalTime() >= von) z.toLocalDate().plusDays(1) else z.toLocalDate()
        return tag.atTime(bis).atZone(berlin).toInstant()
    }
}
