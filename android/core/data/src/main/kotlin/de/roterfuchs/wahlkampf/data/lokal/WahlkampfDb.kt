package de.roterfuchs.wahlkampf.data.lokal

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Zwischenspeicher, damit die Liste auch ohne Netz da ist. Ganzes JSON, Felder brauchen wir hier nicht. */
@Entity(tableName = "aktion")
data class AktionEintrag(
    @PrimaryKey val id: String,
    val gliederungId: String,
    val beginn: Long,
    val json: String,
)

/**
 * Was offline passiert ist und noch zum Server muss. Wird der Reihe nach abgearbeitet.
 */
@Entity(tableName = "ausstehend")
data class Ausstehend(
    @PrimaryKey(autoGenerate = true) val nr: Long = 0,
    val art: String,
    val ziel: String,
    val daten: String = "",
    val erstellt: Long = System.currentTimeMillis(),
    val versuche: Int = 0,
    val fehler: String? = null,
    /** Antwort des Servers bei 409, bleibt liegen bis jemand entscheidet (PER-02) */
    val konflikt: String? = null,
    val erzwingen: Boolean = false,
)

/** NET-05: bleibt auf dem Gerät, geht nie an den Server */
@Entity(tableName = "kontakt")
data class Kontakt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ort: String? = null,
    val notiz: String? = null,
    val kennengelernt: Long = System.currentTimeMillis(),
)

@Dao
interface KontaktDao {
    @Query("select * from kontakt where name like :s or ort like :s or notiz like :s order by kennengelernt desc")
    fun suchen(s: String): Flow<List<Kontakt>>

    @Upsert
    suspend fun speichern(k: Kontakt)

    @Query("delete from kontakt where id = :id")
    suspend fun loeschen(id: Long)
}

@Dao
interface AktionDao {
    @Query("select * from aktion where gliederungId = :g order by beginn")
    suspend fun liste(g: String): List<AktionEintrag>

    @Query("select * from aktion where id = :id")
    suspend fun eine(id: String): AktionEintrag?

    @Upsert
    suspend fun speichern(a: List<AktionEintrag>)

    @Query("delete from aktion where gliederungId = :g")
    suspend fun leeren(g: String)

    @Transaction
    suspend fun ersetzen(g: String, a: List<AktionEintrag>) {
        leeren(g)
        speichern(a)
    }
}

@Dao
interface AusstehendDao {
    @Insert
    suspend fun neu(a: Ausstehend): Long

    @Query("select * from ausstehend order by nr")
    suspend fun alle(): List<Ausstehend>

    @Query("select * from ausstehend order by nr")
    fun beobachten(): Flow<List<Ausstehend>>

    @Query("delete from ausstehend where nr = :nr")
    suspend fun erledigt(nr: Long)

    @Query("update ausstehend set versuche = versuche + 1, fehler = :fehler where nr = :nr")
    suspend fun fehlgeschlagen(nr: Long, fehler: String?)

    @Query("update ausstehend set konflikt = :antwort where nr = :nr")
    suspend fun konflikt(nr: Long, antwort: String)

    @Query("update ausstehend set konflikt = null, fehler = null, erzwingen = 1 where nr = :nr")
    suspend fun erzwingen(nr: Long)
}

@Database(entities = [AktionEintrag::class, Ausstehend::class, Kontakt::class], version = 3)
abstract class WahlkampfDb : RoomDatabase() {
    abstract fun aktionen(): AktionDao
    abstract fun ausstehend(): AusstehendDao
    abstract fun kontakte(): KontaktDao

    companion object {
        fun oeffnen(context: Context): WahlkampfDb {
            System.loadLibrary("sqlcipher")
            val schluessel = DbSchluessel.holen(context)
            return Room.databaseBuilder(context, WahlkampfDb::class.java, "wahlkampf.db")
                .openHelperFactory(SupportOpenHelperFactory(schluessel))
                .addMigrations(VON_1_AUF_2, VON_2_AUF_3)
                .build()
        }
    }
}

val VON_1_AUF_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("alter table ausstehend add column konflikt TEXT")
        db.execSQL("alter table ausstehend add column erzwingen INTEGER NOT NULL DEFAULT 0")
    }
}

val VON_2_AUF_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `kontakt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`ort` TEXT, `notiz` TEXT, `kennengelernt` INTEGER NOT NULL)"
        )
    }
}
