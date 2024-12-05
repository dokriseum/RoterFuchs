package de.roterfuchs.wahlkampf.aktion

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Minimaler iCalendar-Export nach RFC 5545, reicht für Google, Apple und Thunderbird. */
object ICal {

    private val utc = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    fun kalender(name: String, aktionen: List<Aktion>, jetzt: Instant = Instant.now()): String {
        val zeilen = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//roterfuchs//Wahlkampf-App//DE",
            "CALSCALE:GREGORIAN",
            "X-WR-CALNAME:${text(name)}",
        )
        for (a in aktionen) {
            zeilen += "BEGIN:VEVENT"
            zeilen += "UID:${a.id}@wahlkampf-app"
            zeilen += "DTSTAMP:${utc.format(jetzt)}"
            zeilen += "DTSTART:${utc.format(a.beginn)}"
            zeilen += "DTEND:${utc.format(a.ende)}"
            zeilen += "SUMMARY:${text(a.titel)}"
            a.ortText?.let { zeilen += "LOCATION:${text(it)}" }
            a.ort?.let { zeilen += "GEO:${it.lat};${it.lon}" }
            a.treffpunkt?.let { zeilen += "DESCRIPTION:${text("Treffpunkt: $it")}" }
            zeilen += "END:VEVENT"
        }
        zeilen += "END:VCALENDAR"
        return zeilen.joinToString("") { falten(it) + "\r\n" }
    }

    internal fun text(s: String) = s
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    // Zeilen länger als 75 Oktette umbrechen (3.1), nicht mitten in einem UTF-8-Zeichen
    internal fun falten(zeile: String): String {
        if (zeile.toByteArray().size <= 75) return zeile
        val sb = StringBuilder()
        var bytes = 0
        var grenze = 75
        for (ch in zeile) {
            val n = ch.toString().toByteArray().size
            if (bytes + n > grenze) {
                sb.append("\r\n ")
                bytes = 0
                grenze = 74
            }
            sb.append(ch)
            bytes += n
        }
        return sb.toString()
    }
}
