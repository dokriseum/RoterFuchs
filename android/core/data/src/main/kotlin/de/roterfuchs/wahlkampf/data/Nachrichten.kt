package de.roterfuchs.wahlkampf.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.concurrent.TimeUnit

@Serializable
data class Nachricht(
    val id: String,
    val titel: String,
    val text: String,
    val aktionId: String? = null,
    @Serializable(InstantSerializer::class) val erstellt: Instant,
)

@Serializable
data class Reichweite(val umkreis: Int, val abteilung: Int, val ruhezeit: Boolean, val umkreisAbends: Int, val abteilungAbends: Int)

@Serializable
data class BenachrichtigungEinstellung(val spontan: Boolean = false, val abends: Boolean = false, val lat: Double? = null, val lon: Double? = null)

class NachrichtenRepository(private val api: Api) {

    suspend fun neue(): List<Nachricht> = with(api) { client.get("api/nachrichten") { mitToken() }.body() }

    suspend fun gelesen(id: String) {
        with(api) { client.post("api/nachrichten/$id/gelesen") { mitToken() } }
    }

    suspend fun reichweite(gliederung: String, ort: Ort): Reichweite = with(api) {
        client.get("api/benachrichtigung/reichweite") {
            mitToken()
            parameter("gliederung", gliederung)
            parameter("lat", ort.lat)
            parameter("lon", ort.lon)
        }.body()
    }

    suspend fun einstellung(): BenachrichtigungEinstellung =
        with(api) { client.get("api/einstellungen/benachrichtigung") { mitToken() }.body() }

    suspend fun speichern(e: BenachrichtigungEinstellung) {
        with(api) { client.put("api/einstellungen/benachrichtigung") { mitToken(); setBody(e) } }
    }

    companion object {
        const val KANAL = "spontan"

        fun einrichten(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(KANAL, "Spontanaktionen", NotificationManager.IMPORTANCE_DEFAULT))
            // kein FCM, deshalb Abfragen. 15 Minuten ist das Minimum bei WorkManager
            val anfrage = PeriodicWorkRequestBuilder<NachrichtenWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("nachrichten", ExistingPeriodicWorkPolicy.KEEP, anfrage)
        }
    }
}

interface NachrichtenQuelle {
    val nachrichten: NachrichtenRepository
    val angemeldet: Boolean
}

class NachrichtenWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val q = applicationContext as NachrichtenQuelle
        if (!q.angemeldet) return Result.success()
        val neue = runCatching { q.nachrichten.neue() }.getOrElse { return Result.retry() }
        val nm = NotificationManagerCompat.from(applicationContext)
        if (applicationContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return Result.success()
        }
        val start = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
        for (n in neue) {
            val tippen = PendingIntent.getActivity(applicationContext, n.id.hashCode(), start, PendingIntent.FLAG_IMMUTABLE)
            nm.notify(
                n.id.hashCode(),
                NotificationCompat.Builder(applicationContext, NachrichtenRepository.KANAL)
                    .setSmallIcon(R.drawable.ic_benachrichtigung)
                    .setContentTitle(n.titel)
                    .setContentText(n.text)
                    .setContentIntent(tippen)
                    .setAutoCancel(true)
                    .build(),
            )
            // FIXME gelesen ist nicht dasselbe wie zugestellt
            runCatching { q.nachrichten.gelesen(n.id) }
        }
        return Result.success()
    }
}
