package de.roterfuchs.wahlkampf.plakate

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

// ohne Play-Services, damit es auch auf GrapheneOS & Co. läuft
@SuppressLint("MissingPermission")
suspend fun standort(context: Context): Location? {
    val lm = context.getSystemService(LocationManager::class.java)
    return withTimeoutOrNull(10_000) {
        suspendCancellableCoroutine { k ->
            lm.getCurrentLocation(LocationManager.FUSED_PROVIDER, null, context.mainExecutor) { k.resume(it) }
        }
    } ?: lm.getLastKnownLocation(LocationManager.FUSED_PROVIDER)
}

suspend fun adresse(context: Context, lat: Double, lon: Double): String? {
    if (!Geocoder.isPresent()) return null
    return withTimeoutOrNull(5_000) {
        suspendCancellableCoroutine { k ->
            Geocoder(context, Locale.GERMANY).getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(liste: MutableList<android.location.Address>) {
                    k.resume(liste.firstOrNull()?.let { a -> listOfNotNull(a.thoroughfare, a.subThoroughfare).joinToString(" ") })
                }

                override fun onError(meldung: String?) = k.resume(null)
            })
        }
    }
}
