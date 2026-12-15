package de.roterfuchs.wahlkampf.haustuer

import de.roterfuchs.wahlkampf.gebiet.Adresse
import de.roterfuchs.wahlkampf.gebiet.Gebiete
import de.roterfuchs.wahlkampf.gebiet.GebietsArt
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.time.LocalDate
import java.util.UUID

@Service
class Haustueren(private val jdbc: JdbcClient, private val mapper: JsonMapper, private val gebiete: Gebiete) {

    /** Kampagnen von oben (LV, Kreis ...) plus Zusatzfragen der eigenen Abteilung */
    fun kampagnen(gliederungen: Collection<UUID>, abteilung: UUID): List<Kampagne> = jdbc.sql(
        """
        select id, titel, beschreibung, bis, fragen::text as fragen from haustuer.kampagne
        where gliederung_id in (:g) and (bis is null or bis >= current_date)
        order by bis nulls last
        """
    )
        .param("g", gliederungen)
        .query { rs, _ ->
            val id = rs.getObject("id", UUID::class.java)
            val fragen = mapper.readValue<List<Frage>>(rs.getString("fragen")) + zusatz(id, abteilung)
            Kampagne(id, rs.getString("titel"), rs.getString("beschreibung"), rs.getObject("bis", LocalDate::class.java), fragen)
        }
        .list()

    private fun zusatz(kampagne: UUID, abteilung: UUID): List<Frage> = jdbc.sql(
        "select frage::text from haustuer.zusatzfrage where kampagne_id = :k and gliederung_id = :g"
    )
        .param("k", kampagne)
        .param("g", abteilung)
        .query { rs, _ -> mapper.readValue<Frage>(rs.getString(1)).copy(vonAbteilung = true) }
        .list()

    fun routen(kampagne: UUID, abteilung: UUID): List<RouteKurz> = jdbc.sql(
        """
        select r.id, r.name,
            (select coalesce(sum(t.klingeln), 0) from haustuer.tuer t where t.route_id = r.id) as haushalte,
            (select coalesce(sum(b.klingeln), 0) from haustuer.tuer t join haustuer.besuch b on b.tuer_id = t.id
                where t.route_id = r.id) as erledigt
        from haustuer.route r
        where r.kampagne_id = :k and r.gliederung_id = :g
        order by r.name
        """
    )
        .param("k", kampagne)
        .param("g", abteilung)
        .query { rs, _ ->
            val id = rs.getObject("id", UUID::class.java)
            RouteKurz(id, rs.getString("name"), rs.getInt("haushalte"), rs.getInt("erledigt"), team(id))
        }
        .list()

    // TODO Namen kommen aus konto, hier direkt gelesen. Modulith meckert (noch) nicht, weil es nur SQL ist
    private fun team(route: UUID): List<String> = jdbc.sql(
        """
        select p.anzeigename from haustuer.route_person rp join konto.person p on p.id = rp.person_id
        where rp.route_id = :r order by p.anzeigename
        """
    )
        .param("r", route)
        .query(String::class.java)
        .list()
        .filterNotNull()

    /** für die Rechte: Gliederung der Route und wer eingeteilt ist */
    fun zuordnung(route: UUID): Pair<UUID, Set<UUID>>? {
        val g = jdbc.sql("select gliederung_id from haustuer.route where id = :r")
            .param("r", route)
            .query(UUID::class.java)
            .optional()
            .orElse(null) ?: return null
        val team = jdbc.sql("select person_id from haustuer.route_person where route_id = :r").param("r", route).query(UUID::class.java).set().filterNotNull().toSet()
        return g to team
    }

    fun routeDerTuer(tuer: UUID): UUID? = jdbc.sql("select route_id from haustuer.tuer where id = :t")
        .param("t", tuer)
        .query(UUID::class.java)
        .optional()
        .orElse(null)

    fun gliederungDerKampagne(kampagne: UUID): UUID? = jdbc.sql("select gliederung_id from haustuer.kampagne where id = :k")
        .param("k", kampagne)
        .query(UUID::class.java)
        .optional()
        .orElse(null)

    fun route(id: UUID): Route? {
        val kopf = jdbc.sql("select id, name, kampagne_id from haustuer.route where id = :id")
            .param("id", id)
            .query { rs, _ -> Triple(rs.getObject("id", UUID::class.java), rs.getString("name"), rs.getObject("kampagne_id", UUID::class.java)) }
            .optional()
            .orElse(null) ?: return null
        val tueren = jdbc.sql(
            """
            select t.id, t.strasse, t.hausnr, t.klingeln, st_y(t.position::geometry) as lat, st_x(t.position::geometry) as lon,
                   t.reihenfolge, b.geoeffnet, b.gespraeche, b.material, b.kein_interesse, b.am
            from haustuer.tuer t left join haustuer.besuch b on b.tuer_id = t.id
            where t.route_id = :id order by t.reihenfolge
            """
        )
            .param("id", id)
            .query { rs, _ ->
                Tuer(
                    rs.getObject("id", UUID::class.java),
                    rs.getString("strasse"),
                    rs.getString("hausnr"),
                    rs.getInt("klingeln"),
                    rs.getDouble("lat"),
                    rs.getDouble("lon"),
                    rs.getInt("reihenfolge"),
                    rs.getObject("geoeffnet") as Int?,
                    rs.getInt("gespraeche"),
                    rs.getInt("material"),
                    rs.getInt("kein_interesse"),
                    rs.getTimestamp("am")?.toInstant(),
                )
            }
            .list()
        return Route(kopf.first, kopf.second, kopf.third, tueren)
    }

    @Transactional
    fun besuchen(tuer: UUID, b: Besuch, von: UUID) {
        val route = jdbc.sql("select route_id from haustuer.tuer where id = :t")
            .param("t", tuer)
            .query(UUID::class.java)
            .optional()
            .orElseThrow { NoSuchElementException("Tür $tuer") }
        val zahl = b.tueren.groupingBy { it.ergebnis }.eachCount()
        jdbc.sql(
            """
            insert into haustuer.besuch (tuer_id, klingeln, geoeffnet, gespraeche, material, kein_interesse, von)
            values (:t, :k, :o, :g, :m, :n, :v)
            on conflict (tuer_id) do update set klingeln = excluded.klingeln, geoeffnet = excluded.geoeffnet,
                gespraeche = excluded.gespraeche, material = excluded.material, kein_interesse = excluded.kein_interesse,
                am = now(), von = excluded.von
            """
        )
            .param("t", tuer)
            .param("k", b.klingeln)
            .param("o", b.geoeffnet)
            .param("g", zahl[Ergebnis.GESPRAECH] ?: 0)
            .param("m", zahl[Ergebnis.MATERIAL] ?: 0)
            .param("n", zahl[Ergebnis.KEIN_INTERESSE] ?: 0)
            .param("v", von)
            .update()
        // vor Ort gezählt, das stimmt eher als die Adressdaten
        jdbc.sql("update haustuer.tuer set klingeln = :k where id = :t").param("k", b.klingeln).param("t", tuer).update()
        for ((frage, antwort) in b.tueren.flatMap { it.antworten.entries }.map { it.key to it.value }) {
            jdbc.sql("insert into haustuer.antwort (route_id, frage_id, antwort, tag) values (:r, :f, :a, current_date)")
                .param("r", route)
                .param("f", frage)
                .param("a", antwort)
                .update()
        }
    }

    fun leitfaden(kampagne: UUID): Leitfaden? = jdbc.sql("select leitfaden::text, leitfaden_stand from haustuer.kampagne where id = :k and leitfaden is not null")
        .param("k", kampagne)
        .query { rs, _ -> mapper.readValue<Leitfaden>(rs.getString(1)).copy(stand = rs.getObject(2, LocalDate::class.java)) }
        .optional()
        .orElse(null)

    /**
     * DS-02: Ergebnisse nur aus Routen mit mindestens [MINDESTENS] besuchten Haushalten,
     * und je Frage erst ab [MINDESTENS] Antworten. Sonst ließe sich auf einzelne Häuser schließen.
     */
    fun auswertung(kampagne: UUID, fragen: List<Frage>, gliederungen: Collection<UUID>): Auswertung {
        val routen = jdbc.sql(
            """
            select r.id, coalesce(sum(b.klingeln), 0) as besucht
            from haustuer.route r
            left join haustuer.tuer t on t.route_id = r.id
            left join haustuer.besuch b on b.tuer_id = t.id
            where r.kampagne_id = :k and r.gliederung_id in (:g)
            group by r.id
            """
        )
            .param("k", kampagne)
            .param("g", gliederungen)
            .query { rs, _ -> rs.getObject("id", UUID::class.java) to rs.getInt("besucht") }
            .list()
        val gross = routen.filter { it.second >= MINDESTENS }.map { it.first }
        val zahlen = if (gross.isEmpty()) {
            emptyList()
        } else {
            jdbc.sql(
                """
                select frage_id, antwort, count(*) as n from haustuer.antwort
                where route_id in (:r) group by frage_id, antwort
                """
            )
                .param("r", gross)
                .query { rs, _ -> Triple(rs.getString("frage_id"), rs.getString("antwort"), rs.getInt("n")) }
                .list()
        }
        val proFrage = zahlen.groupBy { it.first }
        return Auswertung(
            haushalte = routen.filter { it.first in gross }.sumOf { it.second },
            routenMitgezaehlt = gross.size,
            routenZuKlein = routen.size - gross.size,
            fragen = fragen.map { f ->
                val z = proFrage[f.id].orEmpty()
                FrageAuswertung(
                    f.id,
                    f.text,
                    if (z.sumOf { it.third } < MINDESTENS) null else f.antworten.map { a -> AntwortZahl(a, z.find { it.second == a }?.third ?: 0) },
                )
            },
        )
    }

    /** TZT-01/GEB-05: Fläche zeichnen, Adressen darin werden zu Türen in Laufreihenfolge */
    @Transactional
    fun routeAnlegen(kampagne: UUID, neu: NeueRoute): RouteAngelegt {
        val gebiet = gebiete.flaecheAnlegen(neu.name, GebietsArt.ROUTE, neu.flaeche, neu.gliederungId)
        val id = jdbc.sql(
            "insert into haustuer.route (kampagne_id, gliederung_id, gebiet_id, name) values (:k, :g, :geb, :n) returning id"
        )
            .param("k", kampagne)
            .param("g", neu.gliederungId)
            .param("geb", gebiet)
            .param("n", neu.name)
            .query(UUID::class.java)
            .single()
        laufreihenfolge(gebiete.adressenIn(gebiet)).forEachIndexed { i, a ->
            jdbc.sql(
                """
                insert into haustuer.tuer (route_id, strasse, hausnr, klingeln, position, reihenfolge)
                values (:r, :s, :n, :k, st_setsrid(st_makepoint(:lon, :lat), 4326)::geography, :i)
                """
            )
                .param("r", id)
                .param("s", a.strasse)
                .param("n", a.hausnr)
                .param("k", a.haushalte)
                .param("lon", a.lon)
                .param("lat", a.lat)
                .param("i", i + 1)
                .update()
        }
        neu.team.forEach { p ->
            jdbc.sql("insert into haustuer.route_person (route_id, person_id) values (:r, :p) on conflict do nothing")
                .param("r", id)
                .param("p", p)
                .update()
        }
        val zu = gebiete.verschneidung(gebiet, GebietsArt.ABTEILUNG).map { it.name }
        return RouteAngelegt(routen(kampagne, neu.gliederungId).first { it.id == id }, zu)
    }

    fun teamSetzen(route: UUID, team: List<UUID>) {
        jdbc.sql("delete from haustuer.route_person where route_id = :r").param("r", route).update()
        team.forEach { p ->
            jdbc.sql("insert into haustuer.route_person (route_id, person_id) values (:r, :p)").param("r", route).param("p", p).update()
        }
    }

    companion object {
        /**
         * Nächster Nachbar ab dem westlichsten Haus. Kein echtes Routing über Straßen,
         * reicht aber für 50 Häuser im Kiez. Gleiche Straße wird bevorzugt.
         */
        fun laufreihenfolge(adressen: List<Adresse>): List<Adresse> {
            if (adressen.isEmpty()) return adressen
            val offen = adressen.toMutableList()
            var jetzt = offen.minBy { it.lon }
            offen.remove(jetzt)
            val ergebnis = mutableListOf(jetzt)
            while (offen.isNotEmpty()) {
                val von = jetzt
                jetzt = offen.minBy { abstand(von, it) * if (it.strasse == von.strasse) 0.6 else 1.0 }
                offen.remove(jetzt)
                ergebnis += jetzt
            }
            return ergebnis
        }

        // grob, für kurze Strecken reicht das
        private fun abstand(a: Adresse, b: Adresse): Double {
            val dx = (a.lon - b.lon) * Math.cos(Math.toRadians(a.lat))
            val dy = a.lat - b.lat
            return Math.sqrt(dx * dx + dy * dy)
        }


        const val MINDESTENS = 5
    }
}
