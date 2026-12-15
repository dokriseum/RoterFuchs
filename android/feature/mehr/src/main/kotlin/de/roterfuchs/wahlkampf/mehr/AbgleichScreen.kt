package de.roterfuchs.wahlkampf.mehr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Abgleich
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.StatusAenderung
import de.roterfuchs.wahlkampf.data.json
import de.roterfuchs.wahlkampf.data.lokal.Ausstehend
import de.roterfuchs.wahlkampf.data.uhrzeit
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.KleinKnopf
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import java.time.Instant

@Composable
fun AbgleichScreen(abgleich: Abgleich, zurueck: () -> Unit) {
    val liste by abgleich.ausstehend.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    AbgleichInhalt(
        liste,
        zurueck,
        jetzt = { abgleich.anstossen() },
        meinerGilt = { scope.launch { abgleich.meinerGilt(it) } },
        soLassen = { scope.launch { abgleich.soLassen(it) } },
    )
}

private fun symbol(art: String): ImageVector = when (art) {
    "PLAKAT", "STATUS" -> Icons.Outlined.Description
    "BESUCH" -> Icons.Outlined.DoorFront
    "ANLIEGEN" -> Icons.Outlined.ChatBubbleOutline
    "ANMELDEN" -> Icons.Outlined.HowToReg
    "STRICH" -> Icons.Outlined.Tag
    else -> Icons.Outlined.CloudUpload
}

private fun titel(e: Ausstehend): String = when (e.art) {
    "PLAKAT" -> "Plakat gesetzt"
    "STATUS" -> "Plakat-Status"
    "BESUCH" -> "Haustür-Besuch"
    "ANLIEGEN" -> "Anliegen · ${e.ziel}"
    "ANMELDEN" -> "Anmeldung zur Aktion"
    "STRICH" -> "Strichliste"
    else -> e.art
}

@Composable
fun AbgleichInhalt(
    liste: List<Ausstehend>,
    zurueck: () -> Unit,
    jetzt: () -> Unit,
    meinerGilt: (Long) -> Unit,
    soLassen: (Long) -> Unit,
) {
    val f = Wahlkampf.farben
    val wartend = liste.filter { it.konflikt == null }
    val konflikte = liste.filter { it.konflikt != null }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Ohne Netz und Abgleich", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (wartend.isNotEmpty()) {
                val seit = wartend.minOf { it.erstellt }
                Hinweis(
                    "Offline seit ${uhrzeit(Instant.ofEpochMilli(seit))} Uhr. Alles wird auf dem Gerät gesichert.",
                    HinweisArt.WARNUNG,
                    symbol = Icons.Outlined.WifiOff,
                )
                Spacer(Modifier.height(16.dp))
                Text("Wartet auf Netz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = f.text)
                Spacer(Modifier.height(8.dp))
                Gruppe {
                    wartend.forEachIndexed { i, e ->
                        if (i > 0) Trenner()
                        Zeile(
                            titel(e),
                            untertitel = e.fehler?.let { "Fehler: $it · ${e.versuche} Versuche" } ?: "seit ${uhrzeit(Instant.ofEpochMilli(e.erstellt))} Uhr",
                            symbol = symbol(e.art),
                            pfeil = false,
                        )
                    }
                }
            } else if (konflikte.isEmpty()) {
                Hinweis("Alles abgeglichen.", HinweisArt.OK)
            }
            konflikte.forEach { e ->
                Spacer(Modifier.height(16.dp))
                KonfliktKarte(e, { meinerGilt(e.nr) }, { soLassen(e.nr) })
            }
        }
        if (wartend.isNotEmpty()) {
            HauptKnopf("Jetzt abgleichen", jetzt, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp))
        }
    }
}

@Composable
private fun KonfliktKarte(e: Ausstehend, meinerGilt: () -> Unit, soLassen: () -> Unit) {
    val f = Wahlkampf.farben
    // bisher kommen Konflikte nur vom Plakat-Status
    val server = runCatching { json.decodeFromString<Plakat>(e.konflikt!!) }.getOrNull()
    val ich = runCatching { json.decodeFromString<StatusAenderung>(e.daten) }.getOrNull()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(f.flaeche)
            .border(1.dp, f.gelb, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WarningAmber, null, tint = f.gelb, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Konflikt bei Plakat" + (server?.let { " #${it.nummer}" } ?: ""),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = f.text,
            )
        }
        Spacer(Modifier.height(8.dp))
        val text = if (server != null && ich != null) {
            "Du: „${ich.status.text}“ um ${uhrzeit(ich.am)}. " +
                "Zuletzt gemeldet: „${server.status.text}“ um ${uhrzeit(server.statusAm)}. Der neuere Stand gilt."
        } else {
            "Der Server hat einen anderen Stand."
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text)
        Spacer(Modifier.height(12.dp))
        // klein und in der Karte, der rote Hauptknopf unten bleibt „Jetzt abgleichen“
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KleinKnopf("Meiner gilt", meinerGilt)
            KleinKnopf("So lassen", soLassen, haupt = true)
        }
    }
}
