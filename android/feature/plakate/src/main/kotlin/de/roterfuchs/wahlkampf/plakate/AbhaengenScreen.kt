package de.roterfuchs.wahlkampf.plakate

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.AbhaengRoute
import de.roterfuchs.wahlkampf.data.Ort
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import org.maplibre.android.geometry.LatLng
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun AbhaengenScreen(repo: PlakatRepository, gliederung: String, zurueck: () -> Unit, oeffnen: (String) -> Unit) {
    val context = LocalContext.current
    var route by remember { mutableStateOf<AbhaengRoute?>(null) }
    var darf by remember { mutableStateOf(false) }
    val frage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { darf = it }
    LaunchedEffect(Unit) { frage.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
    LaunchedEffect(darf) {
        // ohne Standort ab Rathaus Lichtenberg, besser als gar nichts
        val l = if (darf) standort(context) else null
        val ort = l?.let { Ort(it.latitude, it.longitude) } ?: Ort(52.5157, 13.4799)
        route = runCatching { repo.abhaengen(gliederung, ort) }.getOrNull()
    }
    AbhaengenInhalt(
        route,
        karte = { r ->
            val erstes = r.route.firstOrNull()
            PlakatKarte(r.route, Modifier.fillMaxSize(), mitte = erstes?.let { LatLng(it.lat, it.lon) } ?: LatLng(52.5065, 13.5105), zoom = 15.0)
        },
        zurueck = zurueck,
        oeffnen = oeffnen,
        starten = { p ->
            // Fußweg in der Karten-App, die auf dem Handy ist
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${p.lat},${p.lon}(Plakat%20${p.nummer})")))
        },
    )
}

@Composable
fun AbhaengenInhalt(
    r: AbhaengRoute?,
    karte: @Composable (AbhaengRoute) -> Unit,
    zurueck: () -> Unit,
    oeffnen: (String) -> Unit,
    starten: (Plakat) -> Unit,
    heute: LocalDate = LocalDate.now(),
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Abhängen", zurueck)
        if (r == null) {
            CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp))
            return
        }
        val wahl = LocalDate.parse(r.wahltag)
        val frist = LocalDate.parse(r.frist)
        val rest = ChronoUnit.DAYS.between(heute, frist)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Hinweis(
                when {
                    heute == wahl -> "Heute ist Wahl. "
                    heute.isAfter(wahl) -> "Wahl war am ${tag(wahl)} "
                    else -> "Wahl ist am ${tag(wahl)} "
                } + "Euer Bezirk verlangt das Abhängen bis ${tag(frist)} " +
                    when {
                        rest > 1 -> "Noch $rest Tage."
                        rest == 1L -> "Noch 1 Tag."
                        rest == 0L -> "Heute ist der letzte Tag."
                        else -> "Frist ist vorbei!"
                    },
                HinweisArt.WARNUNG,
                symbol = Icons.Outlined.Schedule,
            )
            Spacer(Modifier.height(14.dp))
            val anteil = if (r.gesamt == 0) 0f else r.abgehaengt.toFloat() / r.gesamt
            Row {
                Text("${r.abgehaengt} von ${r.gesamt} abgehängt", fontWeight = FontWeight.SemiBold, color = f.text, modifier = Modifier.weight(1f))
                Text("${(anteil * 100).toInt()} %", fontWeight = FontWeight.SemiBold, color = f.text)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { anteil },
                color = f.gruen,
                trackColor = f.linie,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Kürzeste Route für heute · ${r.route.size} Plakate · ${km(r.laengeMeter)}",
                fontWeight = FontWeight.SemiBold,
                color = f.text,
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp))) { karte(r) }
            Spacer(Modifier.height(12.dp))
            Gruppe {
                r.route.firstOrNull()?.let { p ->
                    Zeile(
                        "Nächstes: Plakat #${p.nummer}",
                        untertitel = "${p.traeger.text} · ${r.ersterAbstandMeter?.let { km(it) } ?: "Abstand unbekannt"} entfernt",
                        symbol = Icons.Outlined.Description,
                        symbolRot = true,
                        onClick = { oeffnen(p.id) },
                    )
                    Trenner()
                }
                var erinnern by remember { mutableStateOf(true) }
                Zeile(
                    "Erinnerung täglich 18 Uhr",
                    untertitel = "bis alle abgehängt sind",
                    pfeil = false,
                    rechts = {
                        // TODO an Benachrichtigungen anbinden
                        Switch(erinnern, { erinnern = it }, colors = SwitchDefaults.colors(checkedTrackColor = f.gruen, checkedThumbColor = Color.White))
                    },
                )
            }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp)) {
            HauptKnopf("Route starten", { r.route.firstOrNull()?.let(starten) }, aktiv = r.route.isNotEmpty())
        }
    }
}

private fun tag(d: LocalDate) = "%02d.%02d.".format(d.dayOfMonth, d.monthValue)

private fun km(m: Int) = if (m < 1000) "$m m" else String.format(Locale.GERMANY, "%.1f km", m / 1000.0)
