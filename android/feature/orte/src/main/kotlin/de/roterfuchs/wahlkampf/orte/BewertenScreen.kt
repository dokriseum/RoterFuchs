package de.roterfuchs.wahlkampf.orte

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Bewertung
import de.roterfuchs.wahlkampf.data.Grund
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.data.OrteRepository
import de.roterfuchs.wahlkampf.data.adresse
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.design.ChipAuswahl
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch

data class Entwurf(
    val name: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val typ: OrtTyp = OrtTyp.INFOSTAND,
    val sterne: Int = 0,
    val gruende: Set<Grund> = emptySet(),
)

@Composable
fun BewertenScreen(
    repo: OrteRepository,
    gliederung: String,
    karte: @Composable (lat: Double?, lon: Double?) -> Unit,
    fertig: () -> Unit,
    vorgabe: Entwurf? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var e by remember { mutableStateOf(vorgabe ?: Entwurf()) }
    var fehler by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (e.lat != null) return@LaunchedEffect
        val ort = standort(context) ?: return@LaunchedEffect
        val name = adresse(context, ort.latitude, ort.longitude).orEmpty()
        e = e.copy(lat = ort.latitude, lon = ort.longitude, name = e.name.ifBlank { name })
    }
    BewertenInhalt(e, fehler, karte, { e = it }, zurueck = fertig) {
        val lat = e.lat
        val lon = e.lon
        if (lat == null || lon == null) {
            fehler = "Kein Standort. Ist GPS an?"
            return@BewertenInhalt
        }
        scope.launch {
            runCatching { repo.bewerten(Bewertung(gliederung, e.name, lat, lon, e.typ, e.sterne, e.gruende)) }
                .onSuccess { fertig() }
                .onFailure { fehler = "Speichern ging nicht." }
        }
    }
}

@Composable
fun BewertenInhalt(
    e: Entwurf,
    fehler: String?,
    karte: @Composable (lat: Double?, lon: Double?) -> Unit,
    aendern: (Entwurf) -> Unit,
    zurueck: () -> Unit,
    speichern: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("Standort bewerten", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(2.8f).clip(RoundedCornerShape(14.dp)).background(f.flaeche)) {
                karte(e.lat, e.lon)
            }
            Spacer(Modifier.height(12.dp))
            // Name des Orts, vorbelegt mit der Adresse, meistens will man aber "Ausgang S-Bahn" o.ä.
            BasicTextField(
                e.name,
                { aendern(e.copy(name = it)) },
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = f.text, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(f.rot),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { feld ->
                    if (e.name.isEmpty()) Text("Wie heißt der Ort?", style = MaterialTheme.typography.headlineSmall, color = f.text2)
                    feld()
                },
            )
            Spacer(Modifier.height(14.dp))
            Text("Für welche Aktion?", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            ChipAuswahl(OrtTyp.entries, setOf(e.typ), { it.text }, { aendern(e.copy(typ = it)) })
            Spacer(Modifier.height(14.dp))
            Text("Wie gut?", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { n ->
                    val an = n <= e.sterne
                    IconButton(
                        onClick = { aendern(e.copy(sterne = n)) },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(f.flaeche)
                            .border(1.dp, f.linie, RoundedCornerShape(10.dp)),
                    ) {
                        Icon(if (an) Icons.Outlined.Star else Icons.Outlined.StarOutline, "$n Sterne", tint = f.gelb)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Warum? (mehrere möglich)", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            ChipAuswahl(Grund.entries, e.gruende, { it.text }, { g ->
                aendern(e.copy(gruende = if (g in e.gruende) e.gruende - g else e.gruende + g))
            })
            Spacer(Modifier.height(12.dp))
            Text("Die Bewertung zählt 24 Monate, danach verfällt sie.", style = MaterialTheme.typography.bodySmall, color = f.text2)
            fehler?.let {
                Spacer(Modifier.height(12.dp))
                Hinweis(it, HinweisArt.WARNUNG)
            }
            Spacer(Modifier.height(16.dp))
        }
        HauptKnopf(
            "Bewertung speichern",
            speichern,
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            aktiv = e.sterne > 0 && e.name.isNotBlank(),
        )
    }
}
