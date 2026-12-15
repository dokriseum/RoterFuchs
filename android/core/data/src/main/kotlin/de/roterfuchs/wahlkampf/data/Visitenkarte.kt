package de.roterfuchs.wahlkampf.data

import android.content.Context
import de.roterfuchs.wahlkampf.data.lokal.SicherePrefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

enum class Feld(val text: String) {
    FUNKTION("Funktion"),
    GLIEDERUNG("Gliederung"),
    EMAIL("E-Mail"),
    TELEFON("Telefon"),
    SIGNAL("Signal"),
    THEMEN("Themen"),
}

/** NET-01. Der Name ist immer drauf, alles andere nur wenn freigegeben. */
@Serializable
data class Visitenkarte(
    val name: String,
    val werte: Map<Feld, String> = emptyMap(),
    val frei: Set<Feld> = setOf(Feld.FUNKTION, Feld.GLIEDERUNG, Feld.EMAIL, Feld.THEMEN),
) {
    fun sichtbar(f: Feld): String? = werte[f]?.takeIf { f in frei && it.isNotBlank() }
}

/** vCard 4.0 nach RFC 6350, damit auch Kamera-Apps ohne unsere App was damit anfangen können (NET-02) */
fun vcard(k: Visitenkarte): String {
    val z = mutableListOf("BEGIN:VCARD", "VERSION:4.0", "FN:${esc(k.name)}")
    val teile = k.name.trim().split(" ")
    z += "N:${esc(teile.last())};${esc(teile.dropLast(1).joinToString(" "))};;;"
    k.sichtbar(Feld.GLIEDERUNG)?.let { z += "ORG:${esc(it)}" }
    k.sichtbar(Feld.FUNKTION)?.let { z += "TITLE:${esc(it)}" }
    k.sichtbar(Feld.EMAIL)?.let { z += "EMAIL:${esc(it)}" }
    k.sichtbar(Feld.TELEFON)?.let { z += "TEL;VALUE=uri;TYPE=cell:tel:${it.filter { c -> c.isDigit() || c == '+' }}" }
    k.sichtbar(Feld.SIGNAL)?.let { z += "IMPP:sgnl://signal.me/#p/${it.filter { c -> c.isDigit() || c == '+' }}" }
    k.sichtbar(Feld.THEMEN)?.let { z += "NOTE:${esc("Themen: $it")}" }
    z += "END:VCARD"
    return z.joinToString("\r\n", postfix = "\r\n")
}

private fun esc(s: String) = s.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;").replace("\n", "\\n")

class VisitenkartenSpeicher(context: Context) {
    private val prefs = SicherePrefs(context, "visitenkarte")

    fun laden(): Visitenkarte? = prefs.getString("karte")?.let { runCatching { json.decodeFromString<Visitenkarte>(it) }.getOrNull() }

    fun speichern(k: Visitenkarte) = prefs.putString("karte", json.encodeToString(k))
}
