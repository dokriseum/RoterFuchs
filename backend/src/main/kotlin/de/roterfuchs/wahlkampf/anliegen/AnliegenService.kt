package de.roterfuchs.wahlkampf.anliegen

import de.roterfuchs.wahlkampf.gebiet.Gebiete
import de.roterfuchs.wahlkampf.gebiet.GebietsArt
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.sql.ResultSet
import java.time.LocalDate
import java.util.UUID

@Service
class AnliegenService(
    private val jdbc: JdbcClient,
    private val gebiete: Gebiete,
    @Value("\${wahlkampf.anliegen.frist-tage:14}") private val fristTage: Long,
) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val zufall = SecureRandom()

    @Transactional
    fun aufnehmen(n: NeuesAnliegen, von: UUID): Anliegen {
        // nur der Stimmbezirk, nicht die Koordinate (RUE-02)
        val bezirk = if (n.lat != null && n.lon != null) gebiete.an(n.lat, n.lon, GebietsArt.STIMMBEZIRK)?.schluessel else null
        val token = if (n.kontakt != null) "%d-%s".format(0, kurz()) else null
        val id = jdbc.sql(
            """
            insert into anliegen.anliegen (gliederung_id, quelle, thema, text, stimmbezirk, antwort_gewuenscht, token, von)
            values (:g, :q, :t, :x, :b, :a, :tok, :von) returning id
            """
        )
            .param("g", n.gliederungId)
            .param("q", n.quelle)
            .param("t", n.thema)
            .param("x", n.text)
            .param("b", bezirk)
            .param("a", n.kontakt != null)
            .param("tok", token)
            .param("von", von)
            .query(UUID::class.java)
            .single()
        if (token != null) {
            // Nummer kennen wir erst jetzt, die kommt mit in den Link
            val nr = jdbc.sql("select nummer from anliegen.anliegen where id = :id").param("id", id).query(Int::class.java).single()
            jdbc.sql("update anliegen.anliegen set token = :t where id = :id").param("t", "$nr-${token.substringAfter('-')}").param("id", id).update()
        }
        n.kontakt?.let { k ->
            jdbc.sql(
                """
                insert into anliegen.kontakt (anliegen_id, vorname, kontakt, weg, sprache, einwilligung_text, eingewilligt)
                values (:id, :v, :k, :w, :s, :e, now())
                """
            )
                .param("id", id)
                .param("v", k.vorname)
                .param("k", k.kontakt)
                .param("w", k.weg)
                .param("s", k.sprache)
                .param("e", k.einwilligungText)
                .update()
        }
        schritt(id, AnliegenStatus.NEU, null)
        val a = finde(id)!!
        if (a.token != null) log.info("Statusseite für Anliegen {}: /api/oeffentlich/anliegen/{}", a.nummer, a.token)
        return a
    }

    @Transactional
    fun weiterleiten(id: UUID, an: Zustaendig): Anliegen? {
        val n = jdbc.sql(
            """
            update anliegen.anliegen
               set status = 'WEITERGELEITET', stelle = :s, zustaendig = :z, frist = current_date + :tage::int
             where id = :id and status <> 'BEANTWORTET'
            """
        )
            .param("s", an.stelle.name)
            .param("z", an.name)
            .param("tage", fristTage)
            .param("id", id)
            .update()
        if (n == 0) return null
        schritt(id, AnliegenStatus.WEITERGELEITET, "an ${an.name}")
        return finde(id)
    }

    @Transactional
    fun status(id: UUID, neu: StatusAenderung): Anliegen? {
        val n = jdbc.sql("update anliegen.anliegen set status = :s where id = :id").param("s", neu.status.name).param("id", id).update()
        if (n == 0) return null
        schritt(id, neu.status, neu.text)
        if (neu.status == AnliegenStatus.BEANTWORTET) {
            // nach der Antwort brauchen wir den Kontakt nicht mehr, die Statusseite bleibt
            jdbc.sql("delete from anliegen.kontakt where anliegen_id = :id").param("id", id).update()
            jdbc.sql("update anliegen.anliegen set frist = null where id = :id").param("id", id).update()
        }
        return finde(id)
    }

    fun schritt(id: UUID, status: AnliegenStatus, text: String?) {
        jdbc.sql("insert into anliegen.verlauf (anliegen_id, status, text) values (:id, :s, :t)")
            .param("id", id)
            .param("s", status.name)
            .param("t", text)
            .update()
    }

    fun finde(id: UUID): Anliegen? = jdbc.sql("select * from anliegen.anliegen where id = :id")
        .param("id", id)
        .query { rs, _ -> anliegen(rs) }
        .optional()
        .orElse(null)

    fun gliederung(id: UUID): UUID = jdbc.sql("select gliederung_id from anliegen.anliegen where id = :id")
        .param("id", id)
        .query(UUID::class.java)
        .single()

    /** Gliederung und wer es aufgenommen hat, null wenn es das Anliegen nicht gibt */
    fun herkunft(id: UUID): Pair<UUID, UUID?>? = jdbc.sql("select gliederung_id, von from anliegen.anliegen where id = :id")
        .param("id", id)
        .query { rs, _ -> rs.getObject(1, UUID::class.java) to rs.getObject(2, UUID::class.java) }
        .optional()
        .orElse(null)

    fun perToken(token: String): Anliegen? = jdbc.sql("select * from anliegen.anliegen where token = :t")
        .param("t", token)
        .query { rs, _ -> anliegen(rs) }
        .optional()
        .orElse(null)

    fun liste(gliederungen: Collection<UUID>): List<Anliegen> = jdbc.sql(
        "select * from anliegen.anliegen where gliederung_id in (:g) order by erstellt desc"
    )
        .param("g", gliederungen)
        .query { rs, _ -> anliegen(rs, mitVerlauf = false) }
        .list()

    /** Person will nichts mehr: Kontakt weg, Anliegen bleibt (RUE-08) */
    fun kontaktLoeschen(token: String): Boolean {
        val a = perToken(token) ?: return false
        jdbc.sql("delete from anliegen.kontakt where anliegen_id = :id").param("id", a.id).update()
        jdbc.sql("update anliegen.anliegen set token = null, antwort_gewuenscht = false where id = :id").param("id", a.id).update()
        return true
    }

    private fun kurz(): String {
        val zeichen = "abcdefghkmnpqrstuvwxyz23456789"
        return (1..TOKEN_ZEICHEN).map { zeichen[zufall.nextInt(zeichen.length)] }.joinToString("")
    }

    private fun anliegen(rs: ResultSet, mitVerlauf: Boolean = true): Anliegen {
        val id = rs.getObject("id", UUID::class.java)
        return Anliegen(
            id,
            rs.getInt("nummer"),
            rs.getString("quelle"),
            rs.getString("thema"),
            rs.getString("text"),
            rs.getString("stimmbezirk"),
            AnliegenStatus.valueOf(rs.getString("status")),
            rs.getString("zustaendig"),
            rs.getString("stelle")?.let { Stelle.valueOf(it) },
            rs.getObject("frist", LocalDate::class.java),
            rs.getBoolean("antwort_gewuenscht"),
            rs.getTimestamp("erstellt").toInstant(),
            if (mitVerlauf) verlauf(id) else emptyList(),
            rs.getString("token"),
        )
    }

    private fun verlauf(id: UUID) = jdbc.sql("select status, text, am from anliegen.verlauf where anliegen_id = :id order by am")
        .param("id", id)
        .query { rs, _ -> Schritt(AnliegenStatus.valueOf(rs.getString(1)), rs.getString(2), rs.getTimestamp(3).toInstant()) }
        .list()

    companion object {
        /** 30 Zeichen hoch 12, durchprobieren lohnt sich auch ohne Drossel nicht */
        const val TOKEN_ZEICHEN = 12
    }
}
