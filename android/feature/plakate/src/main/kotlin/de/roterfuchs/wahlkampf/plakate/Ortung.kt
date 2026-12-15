package de.roterfuchs.wahlkampf.plakate

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.maps.MapLibreMap

/** Standort auf Knopfdruck. [starten] fragt beim ersten Mal nach der Erlaubnis. */
class Ortung(val sucht: Boolean, val starten: () -> Unit)

@Composable
fun rememberOrtung(gefunden: (Location) -> Unit): Ortung {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aktuell by rememberUpdatedState(gefunden)
    var sucht by remember { mutableStateOf(false) }

    fun holen() {
        if (sucht) return
        sucht = true
        scope.launch {
            standort(context)?.let(aktuell)
            sucht = false
        }
    }

    val frage = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) holen()
    }
    return Ortung(sucht) {
        if (darfOrten(context)) holen() else frage.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

fun darfOrten(context: Context) =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** blauer Punkt für den eigenen Standort, sobald die Erlaubnis da ist */
@SuppressLint("MissingPermission")
internal fun standortPunkt(map: MapLibreMap, context: Context) {
    if (!darfOrten(context)) return
    val stil = map.style ?: return
    runCatching {
        map.locationComponent.apply {
            if (!isLocationComponentActivated) activateLocationComponent(LocationComponentActivationOptions.builder(context, stil).build())
            isLocationComponentEnabled = true
        }
    }
}

/** kleiner runder Knopf unten rechts auf der Karte, wie man ihn aus Karten-Apps kennt */
@Composable
fun StandortKnopf(ortung: Ortung, modifier: Modifier = Modifier) {
    val f = Wahlkampf.farben
    Surface(
        onClick = ortung.starten,
        shape = CircleShape,
        color = f.flaeche,
        border = BorderStroke(1.dp, f.linie),
        shadowElevation = 2.dp,
        modifier = modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (ortung.sucht) {
                CircularProgressIndicator(Modifier.size(20.dp), color = f.blau, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.MyLocation, "Mein Standort", tint = f.blau)
            }
        }
    }
}
