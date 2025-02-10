package de.roterfuchs.wahlkampf.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.roterfuchs.wahlkampf.data.lokal.Ausstehend
import de.roterfuchs.wahlkampf.data.lokal.WahlkampfDb
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Wer etwas offline Gespeichertes zum Server bringen kann, registriert sich hier je "art". */
fun interface Sender {
    suspend fun senden(eintrag: Ausstehend)
}

class Abgleich(private val context: Context, private val db: WahlkampfDb) {

    val sender = mutableMapOf<String, Sender>()

    val ausstehend = db.ausstehend().beobachten()

    suspend fun merken(art: String, ziel: String, daten: String = "") {
        db.ausstehend().neu(Ausstehend(art = art, ziel = ziel, daten = daten))
        anstossen()
    }

    fun anstossen() {
        val anfrage = OneTimeWorkRequestBuilder<AbgleichWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("abgleich", ExistingWorkPolicy.APPEND_OR_REPLACE, anfrage)
    }

    /** Konflikt: mein Stand wird nochmal geschickt und überschreibt den Server */
    suspend fun meinerGilt(nr: Long) {
        db.ausstehend().erzwingen(nr)
        anstossen()
    }

    suspend fun soLassen(nr: Long) = db.ausstehend().erledigt(nr)

    /** @return true wenn alles durch ist */
    suspend fun abarbeiten(): Boolean {
        for (e in db.ausstehend().alle()) {
            if (e.konflikt != null) continue
            val s = sender[e.art]
            if (s == null) {
                Log.w("Abgleich", "kein Sender für ${e.art}")
                continue
            }
            try {
                s.senden(e)
                db.ausstehend().erledigt(e.nr)
            } catch (ex: IOException) {
                db.ausstehend().fehlgeschlagen(e.nr, ex.message)
                return false
            } catch (ex: ClientRequestException) {
                if (ex.response.status == HttpStatusCode.Conflict) {
                    db.ausstehend().konflikt(e.nr, ex.response.bodyAsText())
                } else {
                    // 4xx: nochmal senden bringt nichts, Eintrag bleibt aber sichtbar
                    db.ausstehend().fehlgeschlagen(e.nr, "${ex.response.status.value}")
                }
            }
        }
        return true
    }
}

class AbgleichWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val abgleich = (applicationContext as AbgleichQuelle).abgleich
        return if (abgleich.abarbeiten()) Result.success() else Result.retry()
    }
}

interface AbgleichQuelle {
    val abgleich: Abgleich
}
