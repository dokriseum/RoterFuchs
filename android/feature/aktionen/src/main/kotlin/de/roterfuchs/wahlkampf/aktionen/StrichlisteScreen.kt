package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.Strichliste
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch

@Composable
fun StrichlisteScreen(repo: AktionenRepository, aktion: Aktion, zurueck: () -> Unit, einladen: () -> Unit, anliegen: () -> Unit) {
    var stand by remember { mutableStateOf(Strichliste()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(aktion.id) { runCatching { repo.strichliste(aktion.id) }.onSuccess { stand = it } }
    StrichlisteInhalt(
        aktion,
        stand,
        zaehlen = { d ->
            stand += d
            scope.launch { repo.zaehlen(aktion.id, d)?.let { stand = it } }
        },
        zurueck = zurueck,
        einladen = einladen,
        anliegen = anliegen,
    )
}

@Composable
fun StrichlisteInhalt(
    aktion: Aktion,
    s: Strichliste,
    zaehlen: (Strichliste) -> Unit,
    zurueck: () -> Unit,
    einladen: () -> Unit,
    anliegen: () -> Unit,
) {
    val f = Wahlkampf.farben
    val meine = aktion.schichten.firstOrNull { it.meinStatus == "ANGEMELDET" }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Infostand läuft", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(
                aktion.titel + (meine?.let { " · Schicht ${zeitraum(it.beginn, it.ende)}" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = f.text2,
            )
            Spacer(Modifier.height(12.dp))
            // große Knöpfe, damit es mit einer Hand und Flyern in der anderen geht (BF-03)
            Zaehler("Gespräche", s.gespraeche, { zaehlen(Strichliste(gespraeche = it)) })
            Zaehler("Flyer verteilt", s.flyer, { zaehlen(Strichliste(flyer = it)) }, schritt = 10)
            Zaehler("Neue Unterstützende", s.unterstuetzende, { zaehlen(Strichliste(unterstuetzende = it)) })
            Spacer(Modifier.height(4.dp))
            Gruppe {
                Zeile("Interessierte Person einladen", untertitel = "Unterstützerkonto per QR oder Link", symbol = Icons.Outlined.GroupAdd, symbolRot = true, onClick = einladen)
                Trenner()
                Zeile("Anliegen aufnehmen", untertitel = "anonym, wird weitergeleitet", symbol = Icons.Outlined.ChatBubbleOutline, symbolRot = true, onClick = anliegen)
            }
        }
        Box(Modifier.background(f.flaeche).navigationBarsPadding().padding(20.dp)) {
            // Nachbereitung geht erst nach dem Ende, über die Aktion
            RahmenKnopf("Stand beenden", zurueck)
        }
    }
}

@Composable
internal fun Zaehler(titel: String, wert: Int, aendern: (Int) -> Unit, schritt: Int = 1) {
    val f = Wahlkampf.farben
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).background(f.flaeche, RoundedCornerShape(14.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = f.text2)
            Text("$wert", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = f.text)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                onClick = { aendern(-schritt) },
                enabled = wert > 0,
                shape = RoundedCornerShape(12.dp),
                color = if (f.dunkel) Color.Black else f.hintergrund,
                modifier = Modifier.size(60.dp),
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Remove, "weniger", tint = f.text) }
            }
            Surface(onClick = { aendern(schritt) }, shape = RoundedCornerShape(12.dp), color = f.rot, modifier = Modifier.width(76.dp).height(76.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Add, "mehr", tint = Color.White, modifier = Modifier.size(32.dp)) }
            }
        }
    }
}
