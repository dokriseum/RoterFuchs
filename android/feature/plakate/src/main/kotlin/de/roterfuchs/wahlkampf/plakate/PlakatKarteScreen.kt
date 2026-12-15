package de.roterfuchs.wahlkampf.plakate

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.design.AuswahlChip
import de.roterfuchs.wahlkampf.design.Chip
import de.roterfuchs.wahlkampf.design.Ecken
import de.roterfuchs.wahlkampf.design.FehlerHinweis
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.KleinKnopf
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.schwebend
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
        KartenUeberlagerung(
            z, vm::motiv, vm::status, vm::alte, setzen, abhaengen, material,
            standort = { StandortKnopf(ortung) },
            nochmal = { vm.laden() },
        )
    }
}

@Composable
fun KartenUeberlagerung(
    z: KartenZustand,
    motiv: (Motiv?) -> Unit,
    status: (PlakatStatus?) -> Unit,
    alte: () -> Unit,
    setzen: () -> Unit,
    abhaengen: () -> Unit,
    material: () -> Unit,
    standort: @Composable () -> Unit = {},
    nochmal: () -> Unit = {},
) {
    val f = Wahlkampf.farben
    val pille = CircleShape
    val karte = RoundedCornerShape(Ecken.gross)
    // alles hier schwebt über dem bunten Kartenbild, deshalb weiche Schatten statt Rahmen
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuswahlChip("Motiv", "Alle Motive", z.motive, z.motiv, { it.name }, motiv, Modifier.schwebend(pille))
            AuswahlChip("Status", "Jeder Status", PlakatStatus.entries, z.status, { it.text }, status, Modifier.schwebend(pille))
            Chip("Älter als 14 Tage", z.nurAlte, alte, Modifier.schwebend(pille))
        }
        val hinweis = Modifier.padding(top = 12.dp).schwebend(RoundedCornerShape(Ecken.mittel))
        z.kontingent?.takeIf { it.genutzt >= it.genehmigt * 0.9 }?.let { k ->
            Hinweis("${k.gliederung}: ${k.genutzt} von ${k.genehmigt} genehmigten Plakaten hängen", HinweisArt.WARNUNG, hinweis)
        }
        if (z.fehler) {
            FehlerHinweis("Plakate konnten nicht geladen werden. Prüf dein Netz und lade neu.", nochmal, hinweis)
        }
        if (z.keinZugriff) {
            Hinweis("Deine Rolle hat keinen Plakatdienst. Frag die Wahlkampfleitung, wenn du mithängen willst.", modifier = hinweis)
        }
        Spacer(Modifier.weight(1f))

        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.CenterEnd) { standort() }
        // eine Karte unten im Daumenbereich: Legende, zwei leise Knöpfe, dann die eine Hauptaktion
        Column(
            Modifier
                .fillMaxWidth()
                .schwebend(karte)
                .clip(karte)
                .background(f.flaeche)
                .padding(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Legende(z.anzahl(PlakatStatus.HAENGT), "hängen", f.gruen)
                Legende(z.anzahl(PlakatStatus.BESCHAEDIGT), "beschädigt", f.gelb)
                Legende(z.anzahl(PlakatStatus.ENTWENDET), "weg", f.rot)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KleinKnopf("Abhängen", abhaengen, Modifier.weight(1f))
                KleinKnopf("Übersicht", material, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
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
        Spacer(Modifier.width(4.dp))
        Text("$anzahl $text", style = MaterialTheme.typography.bodySmall, color = Wahlkampf.farben.text)
    }
}
