package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Ausleihen
import de.roterfuchs.wahlkampf.data.Gegenstand
import de.roterfuchs.wahlkampf.data.MaterialRepository
import de.roterfuchs.wahlkampf.data.berlin
import de.roterfuchs.wahlkampf.data.uhrzeit
import de.roterfuchs.wahlkampf.design.Chip
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.time.format.TextStyle
import java.util.Locale

enum class MaterialFilter(val text: String) { ALLES("Alles"), FREI("Verfügbar"), BEI_MIR("Bei mir") }

@Composable
fun MaterialAusleihenScreen(repo: MaterialRepository, gliederung: String, ich: String?, aktion: String?, zurueck: () -> Unit) {
    var liste by remember { mutableStateOf<List<Gegenstand>>(emptyList()) }
    var neu by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(MaterialFilter.ALLES) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(neu) { runCatching { repo.liste(gliederung) }.onSuccess { liste = it } }
    MaterialAusleihenInhalt(
        liste,
        filter,
        ich,
        { filter = it },
        ausleihen = { g -> scope.launch { runCatching { repo.ausleihen(g.id, Ausleihen(aktionId = aktion)) }; neu++ } },
        // TODO Nachbestellen geht an die Kreisgeschäftsstelle, Weg dahin klären
        nachbestellen = { },
        zurueck = zurueck,
    )
}

@Composable
fun MaterialAusleihenInhalt(
    liste: List<Gegenstand>,
    filter: MaterialFilter,
    ich: String?,
    filtern: (MaterialFilter) -> Unit,
    ausleihen: (Gegenstand) -> Unit,
    nachbestellen: (Gegenstand) -> Unit,
    zurueck: () -> Unit,
) {
    val f = Wahlkampf.farben
    val sichtbar = when (filter) {
        MaterialFilter.ALLES -> liste
        MaterialFilter.FREI -> liste.filter { it.frei > 0 }
        MaterialFilter.BEI_MIR -> liste.filter { g -> g.ausgeliehen.any { it.personId == ich } }
    }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Material in der Abteilung", zurueck)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaterialFilter.entries.forEach { m -> Chip(m.text, m == filter, { filtern(m) }) }
            }
            Spacer(Modifier.height(14.dp))
            Gruppe {
                sichtbar.forEachIndexed { i, g ->
                    if (i > 0) Trenner()
                    val bei = g.ausgeliehen.firstOrNull()
                    val unter = when {
                        g.verbrauch -> "%,d Stück".format(Locale.GERMANY, g.anzahl)
                        bei != null -> "${g.ausgeliehen.size} bei ${bei.name.substringBefore(' ')}" + (bei.bis?.let { " bis ${bisText(it)}" } ?: "")
                        else -> g.lagerort ?: ""
                    }
                    Zeile(
                        if (!g.verbrauch && g.anzahl > 1) "${g.name} (${g.anzahl})" else g.name,
                        untertitel = unter,
                        symbol = Icons.Outlined.Inventory2,
                        pfeil = false,
                        rechts = { Rechts(g, ich, ausleihen, nachbestellen) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Hinweis("Ausgeliehenes Material erscheint bei der Aktion unter „Wer bringt was?“.")
        }
    }
}

private fun bisText(t: java.time.Instant): String {
    val z = t.atZone(berlin)
    return z.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.GERMAN).removeSuffix(".") + " " + uhrzeit(t).removeSuffix(":00") + " Uhr"
}

@Composable
private fun Rechts(g: Gegenstand, ich: String?, ausleihen: (Gegenstand) -> Unit, nachbestellen: (Gegenstand) -> Unit) {
    val f = Wahlkampf.farben
    Column(horizontalAlignment = Alignment.End) {
        val (text, hg, vg) = when {
            g.verbrauch && g.knapp -> Triple("knapp", f.gelb, f.gelb)
            g.verbrauch -> Triple("genug", f.linie, f.text2)
            g.frei == 0 && g.ausgeliehen.any { it.personId == ich } -> Triple("bei dir", f.linie, f.text)
            g.frei == 0 -> Triple("bei ${g.ausgeliehen.first().name.substringBefore(' ')}", f.linie, f.text2)
            else -> Triple("${g.frei} frei", f.linie, f.text2)
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = vg, modifier = Modifier.border(1.dp, hg, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
        val knopf: Pair<String, () -> Unit>? = when {
            g.verbrauch && g.knapp -> "Nachbestellen" to { nachbestellen(g) }
            !g.verbrauch && g.frei > 0 -> "Ausleihen" to { ausleihen(g) }
            else -> null
        }
        knopf?.let { (t, klick) ->
            Spacer(Modifier.height(6.dp))
            OutlinedButton(klick, shape = RoundedCornerShape(50), border = BorderStroke(1.5.dp, f.rot)) { Text(t, color = f.rot) }
        }
    }
}
