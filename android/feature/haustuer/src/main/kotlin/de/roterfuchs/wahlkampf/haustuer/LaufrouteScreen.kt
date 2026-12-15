package de.roterfuchs.wahlkampf.haustuer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.roterfuchs.wahlkampf.data.HaustuerRepository
import de.roterfuchs.wahlkampf.data.Route
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf

@Composable
fun LaufrouteScreen(repo: HaustuerRepository, id: String, zurueck: () -> Unit, tuer: (String) -> Unit) {
    var route by remember { mutableStateOf(repo.ausSpeicher(id)) }
    var neuLaden by remember { mutableStateOf(0) }
    // nach jeder Tür zurück hierher, dann neu holen
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { neuLaden++ }
    LaunchedEffect(neuLaden) { runCatching { repo.route(id) }.onSuccess { route = it } }
    route?.let { LaufrouteInhalt(it, zurueck, tuer) }
}

@Composable
fun LaufrouteInhalt(r: Route, zurueck: () -> Unit, tuer: (String) -> Unit) {
    val f = Wahlkampf.farben
    val naechste = r.naechste
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(r.name, zurueck)
        // TODO Karte mit Potenzial je Straßenabschnitt (D2), bis dahin Liste
        LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp)) {
            items(r.tueren, key = { it.id }) { t ->
                // Form und Farbe zusammen, damit der Stand auch ohne Farbsehen lesbar ist
                val ist = t.id == naechste?.id
                val (symbol, farbe) = when {
                    t.besucht -> Icons.Outlined.CheckCircle to f.gruen
                    ist -> Icons.Outlined.RadioButtonChecked to f.blau
                    else -> Icons.Outlined.RadioButtonUnchecked to f.text2
                }
                Row(
                    Modifier.fillMaxWidth().clickable { tuer(t.id) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(symbol, contentDescription = null, tint = farbe, modifier = Modifier.size(20.dp))
                    Text(
                        t.adresse,
                        color = f.text,
                        fontWeight = if (ist) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(start = 12.dp).weight(1f),
                    )
                    Text(t.stand, style = MaterialTheme.typography.bodySmall, color = f.text2)
                }
            }
        }
        Column(Modifier.background(f.flaeche).navigationBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${r.erledigt} von ${r.haushalte} Haushalten", fontWeight = FontWeight.SemiBold, color = f.text, modifier = Modifier.weight(1f))
                Text(
                    "live fürs Team",
                    style = MaterialTheme.typography.labelSmall,
                    color = f.gruen,
                    modifier = Modifier.border(1.dp, f.gruen.copy(alpha = 0.5f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (r.haushalte == 0) 0f else r.erledigt.toFloat() / r.haushalte },
                color = f.gruen,
                trackColor = f.linie,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(16.dp))
            if (naechste != null) {
                HauptKnopf("Nächstes Haus: ${naechste.adresse}", { tuer(naechste.id) })
            } else {
                HauptKnopf("Route fertig", zurueck)
            }
        }
    }
}
