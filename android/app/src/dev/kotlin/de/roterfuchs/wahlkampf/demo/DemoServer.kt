package de.roterfuchs.wahlkampf.demo

import de.roterfuchs.wahlkampf.data.AbhaengRoute
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.Anliegen
import de.roterfuchs.wahlkampf.data.Ausgeliehen
import de.roterfuchs.wahlkampf.data.Ausleihen
import de.roterfuchs.wahlkampf.data.BenachrichtigungEinstellung
import de.roterfuchs.wahlkampf.data.Besuch
import de.roterfuchs.wahlkampf.data.Bewertung
import de.roterfuchs.wahlkampf.data.Einladung
import de.roterfuchs.wahlkampf.data.Format
import de.roterfuchs.wahlkampf.data.Grund
import de.roterfuchs.wahlkampf.data.GuterOrt
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.data.Kontingent
import de.roterfuchs.wahlkampf.data.Nachbereitung
import de.roterfuchs.wahlkampf.data.NeuesAnliegen
import de.roterfuchs.wahlkampf.data.NeuesPlakat
import de.roterfuchs.wahlkampf.data.Ort
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.Reichweite
import de.roterfuchs.wahlkampf.data.RollenZuordnung
import de.roterfuchs.wahlkampf.data.RouteKurz
import de.roterfuchs.wahlkampf.data.Schicht
import de.roterfuchs.wahlkampf.data.Schritt
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.Spontanaktion
import de.roterfuchs.wahlkampf.data.StatusAenderung
import de.roterfuchs.wahlkampf.data.Stelle
import de.roterfuchs.wahlkampf.data.Strichliste
import de.roterfuchs.wahlkampf.data.Tageszeit
import de.roterfuchs.wahlkampf.data.Uebersicht
import de.roterfuchs.wahlkampf.data.Wahlkreis
import de.roterfuchs.wahlkampf.data.Warnung
import de.roterfuchs.wahlkampf.data.Zustaendig
import de.roterfuchs.wahlkampf.data.json
import de.roterfuchs.wahlkampf.data.nach
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Antwort(val code: Int, val text: String = "", val typ: String = "application/json")

/** Eine Anfrage, so weit der Server sie braucht */
class Anfrage(val methode: String, val pfad: List<String>, val parameter: Map<String, String>, val body: String?) {
    fun p(name: String) = parameter[name]
}

/**
 * Tut so, als wäre er das Backend. Alles liegt im Speicher und ist nach einem
 * Neustart der App wieder wie am Anfang. Antwortet nur auf das, was die App
 * wirklich aufruft, und prüft Rechte nur grob.
 */
class DemoServer(private val daten: DemoDaten = DemoDaten()) {

    private inline fun <reified T> ok(wert: T, code: Int = 200) = Antwort(code, json.encodeToString(wert))
    private fun leer(code: Int = 204) = Antwort(code)
    private fun fehler(code: Int, text: String) = Antwort(code, json.encodeToString(mapOf("fehler" to text)))
    private inline fun <reified T> lesen(a: Anfrage): T = json.decodeFromString(a.body ?: "{}")

    /** macht aus der OkHttp-Anfrage eine Antwort, als käme sie übers Netz */
    fun antwort(req: Request, konto: Testkonto?): Response {
        val body = req.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }
        val url = req.url
        val a = Anfrage(req.method, url.pathSegments, url.queryParameterNames.associateWith { url.queryParameter(it).orEmpty() }, body)
        val antwort = bearbeiten(a, konto)
        // Ktor schaut nur in die Header, nicht auf den Typ vom Body
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(antwort.code)
            .message(if (antwort.code < 400) "OK" else "Demo")
            .header("Content-Type", antwort.typ)
            .body(antwort.text.toResponseBody(antwort.typ.toMediaType()))
            .build()
    }

    @Synchronized
    fun bearbeiten(a: Anfrage, ich: Testkonto?): Antwort {
        val p = a.pfad.dropWhile { it != "api" }.drop(1)
        if (p.firstOrNull() == "oeffentlich") return oeffentlich(a, p.drop(1))
        if (ich == null) return fehler(401, "nicht angemeldet")
        return try {
            when (p.firstOrNull()) {
                "me" -> konto(a, p.drop(1), ich)
                "aktionen" -> aktionen(a, p.drop(1), ich)
                "plakate" -> plakate(a, p.drop(1), ich)
                "haustuer" -> haustuer(a, p.drop(1), ich)
                "anliegen" -> anliegen(a, p.drop(1), ich)
                "material" -> material(a, p.drop(1), ich)
                "nachrichten" -> nachrichten(a, p.drop(1), ich)
                "benachrichtigung" -> if (mitglied(ich, a.p("gliederung") ?: OV)) reichweite() else fehler(403, "Nur für Mitglieder")
                "einstellungen" -> einstellung(a, ich)
                "orte" -> orte(a, p.drop(1), ich)
                "einladungen" -> if (mitglied(ich, a.p("gliederung") ?: OV)) einladung() else fehler(403, "Nur für Mitglieder")
                else -> null
            } ?: fehler(404, "gibt es in der Demo nicht: ${a.methode} /${a.pfad.joinToString("/")}")
        } catch (e: NoSuchElementException) {
            fehler(404, "nicht gefunden")
        }
    }

    // --- Konto

    private fun konto(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? = when {
        p.isEmpty() && a.methode == "GET" -> ok(
            Ich(ich.id, ich.name, ich.rollen.map { (g, r) -> gliederung(g).let { RollenZuordnung(it.id, it.name, it.typ, r) } }),
        )
        p.isEmpty() && a.methode == "DELETE" -> leer()
        p == listOf("export") -> Antwort(
            200,
            buildJsonObject {
                put("person", buildJsonObject { put("id", ich.id); put("anzeigename", ich.name) })
                putJsonArray("rollen") {
                    ich.rollen.forEach { (g, r) -> add(buildJsonObject { put("gliederung", gliederung(g).name); put("rolle", r) }) }
                }
                putJsonArray("teilnahmen") {
                    daten.teilnahmen.filter { it.person == ich.id }.forEach { t ->
                        add(buildJsonObject { put("schicht", t.schicht); put("status", t.status) })
                    }
                }
                put("hinweis", "Offline-Demo, nichts davon liegt auf einem Server")
            }.toString(),
        )
        else -> null
    }

    // --- Aktionen

    // dieselben Rollen wie in den Controllern im Backend
    private fun mitglied(ich: Testkonto, g: String) = ich.hatIn(g, "MITGLIED", "KOORDINATION", "KAMPAGNENLEITUNG")
    private fun leitung(ich: Testkonto, g: String) = ich.hatIn(g, "KOORDINATION", "KAMPAGNENLEITUNG")

    /** Schichten mit Zahlen und meinem Status, so wie der Server sie rechnet */
    private fun fertig(a: Aktion, ich: Testkonto?) = a.copy(
        schichten = a.schichten.map { s ->
            val t = daten.teilnahmen.filter { it.schicht == s.id }
            s.copy(
                angemeldet = t.count { it.status == "ANGEMELDET" },
                warteliste = t.count { it.status == "WARTELISTE" },
                meinStatus = t.firstOrNull { it.person == ich?.id }?.status,
            )
        },
    )

    private fun aktion(id: String) = daten.aktionen.first { it.id == id }

    private fun aktionen(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? {
        val jetzt = Instant.now()
        if (p.isEmpty() && a.methode == "GET") {
            val gl = a.p("gliederung") ?: OV
            val g = unterbau(gl)
            val von = a.p("von")?.let(Instant::parse) ?: jetzt.truncatedTo(ChronoUnit.DAYS)
            val bis = a.p("bis")?.let(Instant::parse) ?: von.plus(60, ChronoUnit.DAYS)
            return ok(
                daten.aktionen
                    .filter { it.gliederungId in g && it.ende >= von && it.beginn < bis }
                    .filter { mitglied(ich, gl) || it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH }
                    .sortedBy { it.beginn }
                    .map { fertig(it, ich) },
            )
        }
        when (p.firstOrNull()) {
            "spontan" -> {
                val s = lesen<Spontanaktion>(a)
                return if (mitglied(ich, s.gliederungId)) spontan(s, ich) else fehler(403, "Nur für Mitglieder")
            }
            "wahlkreis" -> return wahlkreis(ich)
        }
        val id = p.first()
        val rest = p.drop(1)
        return when {
            rest.isEmpty() -> ok(fertig(aktion(id), ich))
            rest.size == 3 && rest[0] == "schichten" && rest[2] == "teilnahme" -> {
                if (a.methode == "DELETE") daten.abmelden(rest[1], ich.id) else daten.anmelden(rest[1], ich.id)
                ok(fertig(aktion(id), ich))
            }
            rest == listOf("genehmigung") -> daten.genehmigungen[id]?.let { ok(it) } ?: fehler(404, "keine Genehmigung")
            rest == listOf("strichliste") -> {
                if (a.methode == "PATCH") {
                    daten.striche[id] = (daten.striche[id] ?: Strichliste()) + lesen<Strichliste>(a)
                }
                ok(daten.striche[id] ?: Strichliste())
            }
            // wie im Backend: name ist hier der Gegenstand, nicht die Person
            rest == listOf("material") -> ok(
                daten.ausleihen.filter { it.aktionId == id }.map { l ->
                    daten.lager.firstOrNull { it.id == daten.gegenstandVon[l.id] }?.let { l.copy(name = it.name) } ?: l
                },
            )
            rest == listOf("nachbereitung") -> nachbereitung(a, aktion(id))
            else -> null
        }
    }

    private val spontanTitel = mapOf(
        AktionsTyp.PLAKATE to "Plakatieren",
        AktionsTyp.VERTEILEN to "Verteilen",
        AktionsTyp.INFOSTAND to "Infostand",
        AktionsTyp.HAUSTUER to "Haustür",
    )

    private fun spontan(s: Spontanaktion, ich: Testkonto): Antwort {
        val beginn = Instant.now().let { if (s.inEinerStunde) it.plus(1, ChronoUnit.HOURS) else it }
        val id = "spontan-${UUID.randomUUID()}"
        val schicht = "$id-s"
        daten.aktionen += Aktion(
            id, s.gliederungId, s.typ, spontanTitel[s.typ] ?: s.typ.text, s.ortText, s.ort,
            beginn, beginn.plus(2, ChronoUnit.HOURS),
            spontan = true,
            schichten = listOf(Schicht(schicht, beginn, beginn.plus(2, ChronoUnit.HOURS), 4)),
        )
        daten.anmelden(schicht, ich.id)
        return ok(fertig(aktion(id), ich), 201)
    }

    private fun wahlkreis(ich: Testkonto): Antwort {
        val g = ich.rollen.firstOrNull { it.second == "KANDIDIERENDE" }?.first ?: return fehler(403, "Nur für Kandidierende")
        val tag = LocalDate.now(BERLIN)
        val von = tag.atStartOfDay(BERLIN).toInstant()
        val bis = tag.plusDays(1).atStartOfDay(BERLIN).toInstant()
        val aktionen = daten.aktionen.filter { it.gliederungId in unterbau(g) && it.ende >= von && it.beginn < bis }
        return ok(Wahlkreis(g, gliederung(g).name.removePrefix("Kreis "), aktionen.sortedBy { it.beginn }.map { fertig(it, ich) }))
    }

    private fun nachbereitung(a: Anfrage, aktion: Aktion): Antwort {
        if (a.methode == "PUT") {
            if (aktion.ende.isAfter(Instant.now())) return fehler(409, "Die Aktion läuft noch")
            daten.nachbereitungen[aktion.id] = lesen<Nachbereitung>(a).copy(am = Instant.now())
        }
        val n = daten.nachbereitungen[aktion.id] ?: run {
            val s = daten.striche[aktion.id] ?: Strichliste()
            val dabei = aktion.schichten.sumOf { sch -> daten.teilnahmen.count { it.schicht == sch.id && it.status == "ANGEMELDET" } }
            Nachbereitung(teilnehmende = dabei, flyer = s.flyer, gespraeche = s.gespraeche)
        }
        return ok(n)
    }

    private fun oeffentlich(a: Anfrage, p: List<String>): Antwort = when (p.firstOrNull()) {
        "aktionen" -> {
            val g = unterbau(a.p("gliederung") ?: OV)
            val jetzt = Instant.now()
            ok(daten.aktionen.filter { it.gliederungId in g && it.sichtbarkeit == Sichtbarkeit.OEFFENTLICH && it.ende > jetzt }
                .sortedBy { it.beginn }.map { fertig(it, null).copy(treffpunkt = null) })
        }
        // in echt kommt jetzt eine Mail mit Bestätigungslink
        "anmeldung" -> leer(202)
        else -> fehler(404, "gibt es in der Demo nicht")
    }

    // --- Plakate

    private fun plakate(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? {
        when (p.firstOrNull()) {
            null -> return if (a.methode == "POST") {
                val n = lesen<NeuesPlakat>(a)
                val plakat = Plakat(
                    n.id, daten.naechsteNummer(), n.gliederungId, n.motivId, n.format, n.traeger, n.lat, n.lon,
                    gesetztAm = n.gesetztAm, statusAm = n.gesetztAm, gesetztVonName = ich.name,
                )
                daten.plakate.removeAll { it.id == n.id }
                daten.plakate += plakat
                ok(plakat, 201)
            } else {
                val gl = a.p("gliederung") ?: OV
                if (!ich.hatIn(gl, "MITGLIED", "KOORDINATION", "KAMPAGNENLEITUNG", "UNTERSTUETZER")) return fehler(403, "keine Rolle hier")
                val g = unterbau(gl)
                val vor = a.p("gesetztVor")?.let(Instant::parse)
                ok(daten.plakate.filter { it.gliederungId in g }
                    .filter { m -> a.p("motiv")?.let { it == m.motivId } ?: true }
                    .filter { vor == null || it.gesetztAm.isBefore(vor) })
            }
            "motive" -> return ok(daten.motive)
            "abhaengen" -> return abhaengen(a)
            "uebersicht" -> return uebersicht()
            "export.csv", "export.geojson" -> {
                if (!leitung(ich, a.p("gliederung") ?: OV)) return fehler(403, "Nur Koordination und Kampagnenleitung")
                return if (p.first() == "export.csv") Antwort(200, csv(), "text/csv") else Antwort(200, geojson(), "application/geo+json")
            }
        }
        val id = p.first()
        val alt = daten.plakate.first { it.id == id }
        return when (p.drop(1)) {
            emptyList<String>() -> ok(alt)
            listOf("status") -> {
                val s = lesen<StatusAenderung>(a)
                val neu = alt.copy(status = s.status, statusAm = s.am)
                daten.plakate[daten.plakate.indexOf(alt)] = neu
                ok(neu)
            }
            else -> null
        }
    }

    private fun abhaengen(a: Anfrage): Antwort {
        val start = Ort(a.p("lat")?.toDouble() ?: 52.5065, a.p("lon")?.toDouble() ?: 13.5105)
        val offen = daten.plakate.filter { it.status == PlakatStatus.HAENGT || it.status == PlakatStatus.BESCHAEDIGT }.toMutableList()
        // einfach immer zum nächsten, für die Demo reicht das
        val route = mutableListOf<Plakat>()
        var hier = start
        var laenge = 0.0
        while (offen.isNotEmpty()) {
            val n = offen.minBy { meter(hier, Ort(it.lat, it.lon)) }
            laenge += meter(hier, Ort(n.lat, n.lon))
            hier = Ort(n.lat, n.lon)
            route += n
            offen -= n
        }
        val erster = route.firstOrNull()?.let { meter(start, Ort(it.lat, it.lon)).toInt() }
        val wahltag = LocalDate.now(BERLIN).minusDays(2)
        return ok(
            AbhaengRoute(
                wahltag.toString(), wahltag.plusDays(7).toString(),
                gesamt = daten.plakate.count { it.status != PlakatStatus.ENTWENDET },
                abgehaengt = daten.plakate.count { it.status == PlakatStatus.ABGEHAENGT },
                route = route,
                laengeMeter = laenge.toInt(),
                ersterAbstandMeter = erster,
            ),
        )
    }

    private fun uebersicht(): Antwort {
        val haengen = daten.plakate.count { it.status == PlakatStatus.HAENGT }
        return ok(
            Uebersicht(
                bestellt = 120,
                haengen = haengen,
                uebrig = 120 - daten.plakate.size,
                kontingente = listOf(
                    Kontingent("Friedrichsfelde/Rummelsburg", "A1", daten.plakate.count { it.format == Format.A1 && it.status != PlakatStatus.ABGEHAENGT }, 110),
                    Kontingent("Friedrichsfelde/Rummelsburg", "A0", daten.plakate.count { it.format == Format.A0 && it.status != PlakatStatus.ABGEHAENGT }, 15),
                ),
                motivtausch = daten.motivtausch(),
            ),
        )
    }

    private fun csv() = buildString {
        appendLine("nummer;status;breite;laenge;gesetzt_am")
        daten.plakate.sortedBy { it.nummer }.forEach { appendLine("${it.nummer};${it.status};${it.lat};${it.lon};${it.gesetztAm}") }
    }

    private fun geojson() = buildJsonObject {
        put("type", "FeatureCollection")
        putJsonArray("features") {
            daten.plakate.forEach { pl ->
                add(
                    buildJsonObject {
                        put("type", "Feature")
                        put("geometry", buildJsonObject {
                            put("type", "Point")
                            putJsonArray("coordinates") { add(JsonPrimitive(pl.lon)); add(JsonPrimitive(pl.lat)) }
                        })
                        put("properties", buildJsonObject { put("nummer", pl.nummer); put("status", pl.status.name) })
                    },
                )
            }
        }
    }.toString()

    // --- Haustür

    private fun haustuer(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? = when {
        p == listOf("kampagnen") -> ok(daten.kampagnen)
        p.size == 3 && p[0] == "kampagnen" && p[2] == "routen" -> ok(
            daten.routen.filter { it.kampagneId == p[1] }.map { r ->
                RouteKurz(r.id, r.name, r.haushalte, r.erledigt, daten.teams[r.id].orEmpty())
            },
        )
        p.size == 3 && p[0] == "kampagnen" && p[2] == "leitfaden" -> ok(daten.leitfaden)
        p.size == 2 && p[0] == "routen" -> ok(daten.routen.first { it.id == p[1] })
        p.size == 3 && p[0] == "tueren" && p[2] == "besuch" -> {
            val b = lesen<Besuch>(a)
            if (b.geoeffnet !in 0..b.klingeln || b.tueren.size != b.geoeffnet) {
                fehler(400, "Zahlen passen nicht zusammen")
            } else {
                val r = daten.routen.first { r -> r.tueren.any { it.id == p[1] } }
                daten.routen[daten.routen.indexOf(r)] = r.copy(
                    tueren = r.tueren.map { if (it.id == p[1]) it.nach(b) else it },
                )
                daten.antworten[p[1]] = b.tueren.flatMap { it.antworten.entries }.associate { it.key to it.value }
                leer(201)
            }
        }
        else -> null
    }

    // --- Anliegen

    private fun anliegen(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? {
        if (p.isEmpty()) {
            if (a.methode == "POST") {
                val n = lesen<NeuesAnliegen>(a)
                val jetzt = Instant.now()
                val neu = Anliegen(
                    "anliegen-${UUID.randomUUID()}", (daten.anliegen.maxOfOrNull { it.nummer } ?: 299) + 1,
                    n.quelle, n.thema, n.text, "Stimmbezirk 0${(1..9).random()}", "NEU",
                    antwortGewuenscht = n.kontakt != null, erstellt = jetzt,
                    verlauf = listOf(Schritt("NEU", null, jetzt)),
                )
                daten.anliegen += neu
                return ok(neu, 201)
            }
            val gl = a.p("gliederung") ?: OV
            if (!leitung(ich, gl)) return fehler(403, "Nur Koordination und Kampagnenleitung")
            return ok(daten.anliegen.sortedByDescending { it.erstellt })
        }
        val alt = daten.anliegen.first { it.id == p[0] }
        fun ersetzen(neu: Anliegen): Antwort {
            daten.anliegen[daten.anliegen.indexOf(alt)] = neu
            return ok(neu)
        }
        return when (p.drop(1)) {
            emptyList<String>() -> ok(alt)
            listOf("stellen") -> ok(
                listOf(
                    Zustaendig(Stelle.ABTEILUNG, gliederung(OV).name, "Abteilung"),
                    Zustaendig(Stelle.KANDIDIERENDE, "Kandidierende im Wahlkreis", "Wahlkreis Lichtenberg"),
                    Zustaendig(Stelle.FRAKTION, "Fraktion", "BVV Lichtenberg"),
                    Zustaendig(Stelle.FACHREFERAT, "Fachreferat Parteivorstand", fachreferat[alt.thema] ?: "Allgemeines"),
                ),
            )
            listOf("weiterleiten") -> {
                if (alt.status == "BEANTWORTET") return fehler(409, "schon beantwortet")
                val an = lesen<Zustaendig>(a)
                ersetzen(
                    alt.copy(
                        status = "WEITERGELEITET", zustaendig = an.name, stelle = an.stelle,
                        frist = LocalDate.now(BERLIN).plusDays(14).toString(),
                        verlauf = alt.verlauf + Schritt("WEITERGELEITET", "an ${an.name}", Instant.now()),
                    ),
                )
            }
            listOf("status") -> {
                val o = json.parseToJsonElement(a.body ?: "{}").jsonObject
                val status = o["status"]?.jsonPrimitive?.content ?: "BEANTWORTET"
                val text = o["text"]?.jsonPrimitive?.content
                ersetzen(
                    alt.copy(
                        status = status,
                        frist = if (status == "BEANTWORTET") null else alt.frist,
                        verlauf = alt.verlauf + Schritt(status, text, Instant.now()),
                    ),
                )
            }
            else -> null
        }
    }

    private val fachreferat = mapOf(
        "Wohnen" to "Bauen und Wohnen",
        "Bus und Bahn" to "Verkehr",
        "Kita und Schule" to "Bildung",
        "Sicherheit" to "Innen und Recht",
        "Sauberkeit" to "Umwelt",
    )

    // --- Material

    private fun material(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? = when {
        p.isEmpty() -> ok(daten.gegenstaende())
        p.size == 2 && p[1] == "ausleihen" -> {
            val l = lesen<Ausleihen>(a)
            val g = daten.lager.first { it.id == p[0] }
            if (g.art == "VERBRAUCH") {
                daten.lager[daten.lager.indexOf(g)] = g.copy(anzahl = (g.anzahl - l.anzahl).coerceAtLeast(0))
            }
            daten.ausleihen += Ausgeliehen("ausleihe-${UUID.randomUUID()}", ich.id, ich.name, l.aktionId, l.anzahl, l.bis).also {
                daten.gegenstandVon[it.id] = g.id
            }
            leer(201)
        }
        p.size == 3 && p[0] == "ausleihe" && p[2] == "zurueck" -> {
            daten.ausleihen.removeAll { it.id == p[1] }
            leer()
        }
        else -> null
    }

    // --- Benachrichtigungen

    private fun nachrichten(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? = when {
        p.isEmpty() -> ok(daten.nachrichten.filter { (ich.id to it.id) !in daten.gelesen })
        p.size == 2 && p[1] == "gelesen" -> {
            daten.gelesen += ich.id to p[0]
            leer()
        }
        else -> null
    }

    private fun reichweite(): Antwort {
        val stunde = LocalTime.now(BERLIN).hour
        return ok(Reichweite(umkreis = 14, abteilung = 37, ruhezeit = stunde >= 21 || stunde < 8, umkreisAbends = 6, abteilungAbends = 22))
    }

    private fun einstellung(a: Anfrage, ich: Testkonto): Antwort {
        if (a.methode == "PUT") daten.einstellungen[ich.id] = lesen(a)
        return ok(daten.einstellungen[ich.id] ?: BenachrichtigungEinstellung())
    }

    // --- Standorte

    private fun orte(a: Anfrage, p: List<String>, ich: Testkonto): Antwort? = when (p.firstOrNull()) {
        "bewertungen" -> {
            daten.bewertungen += lesen<Bewertung>(a) to Instant.now()
            leer(201)
        }
        "warnungen" -> {
            val g = a.p("gliederung") ?: OV
            if (!leitung(ich, g)) {
                fehler(404, "keine")
            } else {
                val n = daten.bewertungen.filter { (b, _) -> Grund.KONFLIKTE in b.gruende }
                    .groupBy { it.first.name }.count { it.value.size >= 2 }
                if (n == 0) fehler(404, "keine")
                else ok(Warnung(n, "An $n ${if (n == 1) "Ort wurden" else "Orten wurden"} Teams mehrfach angefeindet. Details nur zusammengefasst."))
            }
        }
        null -> {
            val typ = OrtTyp.valueOf(a.p("typ") ?: "INFOSTAND")
            val zeit = a.p("zeit")?.let { Tageszeit.valueOf(it) }
            val grenzen = mapOf(Tageszeit.VORMITTAG to 6..11, Tageszeit.NACHMITTAG to 12..16, Tageszeit.ABEND to 17..22)
            ok(
                daten.bewertungen
                    .filter { (b, am) -> b.typ == typ && (zeit == null || am.atZone(BERLIN).hour in grenzen.getValue(zeit)) }
                    .groupBy { it.first.name }
                    .map { (name, liste) ->
                        val b = liste.map { it.first }
                        GuterOrt(
                            name, b.map { it.lat }.average(), b.map { it.lon }.average(),
                            b.map { it.sterne }.average(), b.size,
                            b.flatMap { it.gruende }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key },
                        )
                    }
                    .sortedByDescending { it.schnitt },
            )
        }
        else -> null
    }

    private fun einladung(): Antwort {
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        return ok(Einladung(token, "http://localhost:8080/einladung/$token", Instant.now().plus(7, ChronoUnit.DAYS), "https://www.spd.de/"), 201)
    }

    private fun meter(a: Ort, b: Ort): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }
}
