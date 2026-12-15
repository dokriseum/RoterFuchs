package de.roterfuchs.wahlkampf.heute

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.aktionen.AktionZeile
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.berlin
import de.roterfuchs.wahlkampf.design.Abschnitt
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.SymbolKachel
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import java.time.LocalDate
import java.time.LocalTime

private fun gruss(): String = when (LocalTime.now(berlin).hour) {
    in 4..10 -> "Guten Morgen"
    in 11..17 -> "Hallo"
    else -> "Guten Abend"
}

@Composable
fun HeuteScreen(
    vorname: String?,
    wartend: Int,
    konflikte: Int,
    aktionen: AktionenRepository,
    gliederung: String,
    oeffnen: (String) -> Unit,
    plakatSetzen: () -> Unit,
    spontan: () -> Unit,
    haustuer: () -> Unit,
    anliegen: () -> Unit,
    abgleich: () -> Unit,
) {
    val f = Wahlkampf.farben
    var heute by remember { mutableStateOf<List<Aktion>>(emptyList()) }
    LaunchedEffect(gliederung) {
        runCatching { aktionen.liste(gliederung) }.onSuccess { l ->
            val d = LocalDate.now(berlin)
            heute = l.filter { it.beginn.atZone(berlin).toLocalDate() == d }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(f.hintergrund)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Text(
            if (vorname != null) "${gruss()}, $vorname" else gruss(),
            style = MaterialTheme.typography.displaySmall,
            color = f.text,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        if (konflikte > 0) {
            Hinweis(
                if (konflikte == 1) "Ein Konflikt beim Abgleich. Bitte entscheiden." else "$konflikte Konflikte beim Abgleich. Bitte entscheiden.",
                HinweisArt.WARNUNG,
                Modifier.clickable(onClick = abgleich),
            )
            Spacer(Modifier.height(12.dp))
        }
        if (wartend > 0) {
            Hinweis(
                "Offline · $wartend ${if (wartend == 1) "Eintrag wartet" else "Einträge warten"} auf Netz",
                HinweisArt.WARNUNG,
                Modifier.clickable(onClick = abgleich),
                symbol = Icons.Outlined.WifiOff,
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kachel("Plakat setzen", Icons.Outlined.Description, plakatSetzen, Modifier.weight(1f))
            Kachel("Spontan­aktion", Icons.Outlined.FlashOn, spontan, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kachel("Haustür starten", Icons.Outlined.MeetingRoom, haustuer, Modifier.weight(1f))
            Kachel("Anliegen erfassen", Icons.Outlined.ChatBubbleOutline, anliegen, Modifier.weight(1f))
        }
        Abschnitt("Heute in deiner Nähe")
        if (heute.isEmpty()) {
            Text("Heute ist nichts geplant. Unter „Aktionen“ stehen die nächsten Tage.", color = f.text2, style = MaterialTheme.typography.bodyMedium)
        } else {
            Gruppe {
                heute.forEachIndexed { i, a ->
                    if (i > 0) Trenner()
                    AktionZeile(a) { oeffnen(a.id) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Kachel(titel: String, symbol: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val f = Wahlkampf.farben
    Column(
        modifier
            .heightIn(min = 112.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(f.flaeche)
            .border(1.dp, f.linie, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        SymbolKachel(symbol, f.rot, groesse = 44)
        Spacer(Modifier.height(12.dp))
        Text(titel, style = MaterialTheme.typography.titleMedium, color = f.text)
    }
}
