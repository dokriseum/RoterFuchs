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
)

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
}

@Database(entities = [AktionEintrag::class, Ausstehend::class], version = 1)
abstract class WahlkampfDb : RoomDatabase() {
    abstract fun aktionen(): AktionDao
    abstract fun ausstehend(): AusstehendDao

    companion object {
        fun oeffnen(context: Context): WahlkampfDb {
            System.loadLibrary("sqlcipher")
            val schluessel = DbSchluessel.holen(context)
            return Room.databaseBuilder(context, WahlkampfDb::class.java, "wahlkampf.db")
                .openHelperFactory(SupportOpenHelperFactory(schluessel))
                .build()
        }
    }
}
