package de.roterfuchs.wahlkampf.anliegen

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Anliegen
import de.roterfuchs.wahlkampf.data.AnliegenRepository
import de.roterfuchs.wahlkampf.data.Zustaendig
import de.roterfuchs.wahlkampf.data.tagKurz
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun WeiterleitenScreen(repo: AnliegenRepository, id: String, zurueck: () -> Unit) {
    val scope = rememberCoroutineScope()
    val a by produceState<Anliegen?>(null, id) { value = runCatching { repo.eins(id) }.getOrNull() }
    val stellen by produceState(emptyList<Zustaendig>(), id) { value = runCatching { repo.stellen(id) }.getOrDefault(emptyList()) }
    var gewaehlt by remember { mutableStateOf<Zustaendig?>(null) }
    var fehler by remember { mutableStateOf(false) }
    val anliegen = a ?: return

    WeiterleitenInhalt(anliegen, stellen, gewaehlt, fehler, { gewaehlt = it }, zurueck) {
        val z = gewaehlt ?: return@WeiterleitenInhalt
        scope.launch {
            runCatching { repo.weiterleiten(id, z) }
                .onSuccess { zurueck() }
                .onFailure { fehler = true }
        }
    }
}

private val quellen = Quelle.entries.associate { it.name to it.text }

@Composable
fun WeiterleitenInhalt(
    a: Anliegen,
    stellen: List<Zustaendig>,
    gewaehlt: Zustaendig?,
    fehler: Boolean,
    waehlen: (Zustaendig) -> Unit,
    zurueck: () -> Unit,
    weiterleiten: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Anliegen #${a.nummer}", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Marke(a.status.lowercase().replace('_', ' '), f.rot.copy(alpha = 0.5f), f.rot)
                Text(a.thema, style = MaterialTheme.typography.labelLarge, color = f.text)
                if (a.antwortGewuenscht) Marke("Antwort gewünscht", f.linie, f.text2)
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(f.flaeche).padding(16.dp)) {
                Text(a.text, color = f.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull(a.stimmbezirk?.let { "Stimmbezirk $it" }, quellen[a.quelle], tagKurz(a.erstellt)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = f.text2,
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Wer kümmert sich?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(f.flaeche)) {
                stellen.forEachIndexed { i, z ->
                    if (i > 0) Trenner()
                    val an = z == gewaehlt
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .then(if (an) Modifier.border(2.dp, f.gruen, RoundedCornerShape(4.dp)) else Modifier)
                            .clickable { waehlen(z) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(z.name, fontWeight = FontWeight.SemiBold, color = f.text)
                            Text(z.beschreibung, style = MaterialTheme.typography.bodySmall, color = f.text2)
                        }
                        Icon(if (an) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = if (an) f.text else f.text2)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("NEU", "WEITERGELEITET", "BEANTWORTET").forEach { s ->
                    if (s == a.status) Marke(s.lowercase(), f.rot.copy(alpha = 0.5f), f.rot)
                    else Text(s.lowercase(), style = MaterialTheme.typography.labelMedium, color = f.text2)
                }
                Text(a.frist?.let { "Frist bis " + LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d.M.")) } ?: "Frist 14 Tage", style = MaterialTheme.typography.labelMedium, color = f.text2)
            }
            if (fehler) {
                Spacer(Modifier.height(12.dp))
                Hinweis("Weiterleiten hat nicht geklappt.", HinweisArt.WARNUNG)
            }
        }
        HauptKnopf("Weiterleiten", weiterleiten, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), aktiv = gewaehlt != null)
    }
}

@Composable
private fun Marke(text: String, hg: Color, vg: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = vg,
        modifier = Modifier.border(1.dp, hg, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
