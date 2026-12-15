package de.roterfuchs.wahlkampf.plakate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.Format
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.NeuesPlakat
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.Traeger
import de.roterfuchs.wahlkampf.data.adresse
import de.roterfuchs.wahlkampf.design.Abschnitt
import de.roterfuchs.wahlkampf.design.ChipAuswahl
import de.roterfuchs.wahlkampf.design.Ecken
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.schwebend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

data class SetzenZustand(
    val schritt: Int = 1,
    val lat: Double? = null,
    val lon: Double? = null,
    val genauigkeit: Float? = null,
    /** zählt hoch bei jedem GPS-Treffer, damit die Karte auch bei gleichem Ort neu zentriert */
    val ortung: Int = 0,
    val adresse: String? = null,
    val motive: List<Motiv> = emptyList(),
    val motiv: Motiv? = null,
    val format: Format = Format.A1,
    val traeger: Traeger = Traeger.LATERNE,
    val speichert: Boolean = false,
)

class SetzenViewModel(private val repo: PlakatRepository, private val gliederung: String) : ViewModel() {
    private val _zustand = MutableStateFlow(SetzenZustand())
    val zustand = _zustand.asStateFlow()

    init {
        viewModelScope.launch {
            val m = runCatching { repo.motive() }.getOrDefault(emptyList())
            _zustand.update { it.copy(motive = m, motiv = m.firstOrNull()) }
        }
    }

    fun gps(lat: Double, lon: Double, genau: Float?) =
        _zustand.update { it.copy(lat = lat, lon = lon, genauigkeit = genau, ortung = it.ortung + 1) }
    fun adresse(a: String?) = _zustand.update { it.copy(adresse = a) }
    fun weiter(lat: Double, lon: Double) = _zustand.update { it.copy(lat = lat, lon = lon, schritt = 2) }
    fun zurueck() = _zustand.update { it.copy(schritt = 1) }
    fun motiv(m: Motiv) = _zustand.update { it.copy(motiv = m) }
    fun format(f: Format) = _zustand.update { it.copy(format = f) }
    fun traeger(t: Traeger) = _zustand.update { it.copy(traeger = t) }

    fun speichern(fertig: (String, Boolean) -> Unit) {
        val z = _zustand.value
        if (z.speichert || z.lat == null || z.lon == null) return
        _zustand.update { it.copy(speichert = true) }
        viewModelScope.launch {
            val neu = NeuesPlakat(gliederungId = gliederung, motivId = z.motiv?.id, format = z.format, traeger = z.traeger, lat = z.lat, lon = z.lon)
            fertig(neu.id, repo.setzen(neu))
        }
    }
}

@Composable
fun PlakatSetzenScreen(repo: PlakatRepository, gliederung: String, abbrechen: () -> Unit, fertig: (id: String, online: Boolean) -> Unit) {
    val vm: SetzenViewModel = viewModel { SetzenViewModel(repo, gliederung) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ortung = rememberOrtung { vm.gps(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null) }
    // beim Öffnen einmal orten, danach über den Knopf so oft man will
    LaunchedEffect(Unit) { ortung.starten() }

    if (z.schritt == 1) {
        var karte by remember { mutableStateOf<MapLibreMap?>(null) }
        LaunchedEffect(z.ortung, karte) {
            val m = karte ?: return@LaunchedEffect
            val lat = z.lat ?: return@LaunchedEffect
            standortPunkt(m, context)
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, z.lon!!), 18.0))
        }
        PositionInhalt(
            z,
            karte = {
                PlakatKarte(emptyList(), Modifier.fillMaxSize(), onKarte = { m ->
                    karte = m
                    // die Adresse folgt der Nadel, nicht nur dem GPS
                    m.addOnCameraIdleListener {
                        val ziel = m.cameraPosition.target ?: return@addOnCameraIdleListener
                        scope.launch { vm.adresse(adresse(context, ziel.latitude, ziel.longitude)) }
                    }
                })
            },
            standort = { StandortKnopf(ortung) },
            zurueck = abbrechen,
            passt = {
                val ziel = karte?.cameraPosition?.target
                if (ziel != null) vm.weiter(ziel.latitude, ziel.longitude)
            },
        )
    } else {
        AngabenInhalt(z, vm::zurueck, vm::motiv, vm::format, vm::traeger, speichern = { vm.speichern(fertig) })
    }
}

@Composable
fun PositionInhalt(
    z: SetzenZustand,
    karte: @Composable () -> Unit,
    zurueck: () -> Unit,
    passt: () -> Unit,
    standort: @Composable () -> Unit = {},
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Plakat setzen", zurueck)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            karte()
            // Nadel bleibt in der Mitte, verschoben wird die Karte darunter
            Column(Modifier.align(Alignment.Center).offset(y = (-20).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.LocationOn, null, tint = f.rot, modifier = Modifier.size(48.dp))
                Text(
                    "Karte verschieben",
                    style = MaterialTheme.typography.labelMedium,
                    color = f.text,
                    modifier = Modifier
                        .schwebend(RoundedCornerShape(Ecken.klein))
                        .clip(RoundedCornerShape(Ecken.klein))
                        .background(f.flaeche)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            z.genauigkeit?.let { g ->
                // über 20 m liegt man schnell auf der falschen Straßenseite
                val genau = g <= GENAU_METER
                Row(
                    Modifier
                        .padding(12.dp)
                        .schwebend(RoundedCornerShape(Ecken.klein))
                        .clip(RoundedCornerShape(Ecken.klein))
                        .background(f.flaeche)
                        .then(if (genau) Modifier else Modifier.border(1.dp, f.gelb.copy(alpha = 0.6f), RoundedCornerShape(Ecken.klein)))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (genau) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        null,
                        tint = if (genau) f.gruen else f.gelb,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (genau) "GPS ± ${g.toInt()} m" else "GPS ungenau (± ${g.toInt()} m), Nadel prüfen",
                        style = MaterialTheme.typography.labelMedium,
                        color = f.text,
                    )
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) { standort() }
        }
        Column(Modifier.background(f.flaeche).navigationBarsPadding().padding(20.dp)) {
            Text(z.adresse ?: "Position wird gesucht …", style = MaterialTheme.typography.titleMedium, color = f.text)
            // TODO Abstand zur nächsten Sperrzone anzeigen (PLA-06)
            Spacer(Modifier.height(16.dp))
            HauptKnopf("Position passt", passt, aktiv = z.lat != null)
        }
    }
}

private const val GENAU_METER = 20f

@Composable
fun AngabenInhalt(
    z: SetzenZustand,
    zurueck: () -> Unit,
    motiv: (Motiv) -> Unit,
    format: (Format) -> Unit,
    traeger: (Traeger) -> Unit,
    speichern: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Plakat setzen", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Abschnitt("Motiv")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                z.motive.forEachIndexed { i, m ->
                    MotivKarte(m, i, m == z.motiv, { motiv(m) }, Modifier.weight(1f))
                }
            }
            Abschnitt("Format")
            ChipAuswahl(Format.entries, setOf(z.format), { it.text }, format)
            Abschnitt("Befestigt an")
            ChipAuswahl(Traeger.entries, setOf(z.traeger), { it.text }, traeger)
            Spacer(Modifier.height(16.dp))
            Surface(
                onClick = { /* TODO Foto, Kamera kommt mit Visitenkarten-Scan */ },
                shape = RoundedCornerShape(12.dp),
                color = f.flaeche,
                border = BorderStroke(1.dp, f.linie),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PhotoCamera, null, tint = f.text2)
                    Spacer(Modifier.width(12.dp))
                    Text("Foto hinzufügen (optional)", color = f.text2)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Funktioniert auch ohne Netz. Wir übertragen, sobald du wieder online bist.",
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
            )
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp)) {
            HauptKnopf("Plakat speichern", speichern, aktiv = !z.speichert)
        }
    }
}

private val motivFarben = listOf(Color(0xFF5A1015), Color(0xFF10264F), Color(0xFF4A3A10))

@Composable
private fun MotivKarte(m: Motiv, i: Int, an: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val f = Wahlkampf.farben
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(f.flaeche)
            .border(if (an) 2.dp else 1.dp, if (an) f.rot else f.linie, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        // Platzhalter bis es echte Vorschaubilder vom Server gibt
        Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(8.dp)).background(motivFarben[i % motivFarben.size]))
        Spacer(Modifier.height(8.dp))
        Text(m.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = f.text)
        m.beschreibung?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = f.text2, maxLines = 2) }
    }
}
