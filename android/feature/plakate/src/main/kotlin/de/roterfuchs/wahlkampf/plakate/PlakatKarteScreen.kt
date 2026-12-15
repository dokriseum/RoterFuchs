package de.roterfuchs.wahlkampf.plakate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.design.Chip
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Wahlkampf
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

@Composable
fun PlakatKarteScreen(
    repo: PlakatRepository,
    gliederung: String,
    setzen: () -> Unit,
    oeffnen: (String) -> Unit,
    abhaengen: () -> Unit,
    material: () -> Unit,
) {
    val vm: PlakateViewModel = viewModel { PlakateViewModel(repo, gliederung) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var karte by remember { mutableStateOf<MapLibreMap?>(null) }
    val ortung = rememberOrtung { o ->
        karte?.let { m ->
            standortPunkt(m, context)
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(o.latitude, o.longitude), 16.0))
        }
    }
    Box(Modifier.fillMaxSize()) {
        PlakatKarte(z.sichtbar, Modifier.fillMaxSize(), antippen = oeffnen, onKarte = { karte = it })
        KartenUeberlagerung(z, vm::naechstesMotiv, vm::naechsterStatus, vm::alte, setzen, abhaengen, material, standort = { StandortKnopf(ortung) })
    }
}

@Composable
fun KartenUeberlagerung(
    z: KartenZustand,
    motiv: () -> Unit,
    status: () -> Unit,
    alte: () -> Unit,
    setzen: () -> Unit,
    abhaengen: () -> Unit,
    material: () -> Unit,
    standort: @Composable () -> Unit = {},
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(z.motiv?.name ?: "Alle Motive", z.motiv == null, motiv)
            Chip(z.status?.text ?: "Status", z.status != null, status)
            Chip("Älter 14 Tage", z.nurAlte, alte)
        }
        z.kontingent?.takeIf { it.genutzt >= it.genehmigt * 0.9 }?.let { k ->
            Spacer(Modifier.height(10.dp))
            Hinweis("${k.gliederung}: ${k.genutzt} von ${k.genehmigt} genehmigten Plakaten hängen", HinweisArt.WARNUNG)
        }
        if (z.fehler) {
            Spacer(Modifier.height(10.dp))
            Hinweis("Plakate konnten nicht geladen werden.", HinweisArt.WARNUNG)
        }
        if (z.keinZugriff) {
            Spacer(Modifier.height(10.dp))
            Hinweis("Deine Rolle hat keinen Plakatdienst. Frag die Wahlkampfleitung, wenn du mithängen willst.")
        }
        Spacer(Modifier.weight(1f))

        Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.CenterEnd) { standort() }
        // eine Karte unten: Legende, darunter zwei leise Links, dann die eine Hauptaktion
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(f.flaeche)
                .border(1.dp, f.linie, RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Legende(z.anzahl(PlakatStatus.HAENGT), "hängen", f.gruen)
                Legende(z.anzahl(PlakatStatus.BESCHAEDIGT), "beschädigt", f.gelb)
                Legende(z.anzahl(PlakatStatus.ENTWENDET), "weg", f.rot)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Rahmen("Abhängen", abhaengen, Modifier.weight(1f))
                Rahmen("Übersicht", material, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            HauptKnopf("Plakat hier setzen", setzen)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "© OpenStreetMap-Mitwirkende",
            style = MaterialTheme.typography.labelSmall,
            color = f.text2,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

@Composable
private fun Legende(anzahl: Int, text: String, farbe: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(farbe))
        Spacer(Modifier.width(5.dp))
        Text("$anzahl $text", style = MaterialTheme.typography.bodySmall, color = Wahlkampf.farben.text)
    }
}

@Composable
private fun Rahmen(text: String, onClick: () -> Unit, modifier: Modifier) {
    val f = Wahlkampf.farben
    OutlinedButton(
        onClick,
        modifier,
        shape = CircleShape,
        border = BorderStroke(1.dp, f.linie),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(text, color = f.text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
