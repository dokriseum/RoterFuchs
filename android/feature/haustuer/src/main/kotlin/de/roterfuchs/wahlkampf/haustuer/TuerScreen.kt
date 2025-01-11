package de.roterfuchs.wahlkampf.haustuer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Besuch
import de.roterfuchs.wahlkampf.data.Ergebnis
import de.roterfuchs.wahlkampf.data.Frage
import de.roterfuchs.wahlkampf.data.HaustuerRepository
import de.roterfuchs.wahlkampf.data.Tuer
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch

@Composable
fun TuerScreen(repo: HaustuerRepository, route: String, tuer: String, fertig: () -> Unit) {
    val r = repo.ausSpeicher(route) ?: return
    val fragen = repo.fragen(r.kampagneId)
    val t = r.tueren.find { it.id == tuer } ?: return
    val nr = r.tueren.indexOf(t) + 1
    val scope = rememberCoroutineScope()
    var gespraech by remember { mutableStateOf(false) }
    val antworten = remember { mutableStateMapOf<String, String>() }
    var frage by remember { mutableStateOf(0) }

    fun speichern(e: Ergebnis) = scope.launch {
        repo.besuchen(route, tuer, Besuch(e, antworten.toMap()))
        fertig()
    }

    if (!gespraech || fragen.isEmpty()) {
        AnDerTuerInhalt(t, nr, r.tueren.size, zurueck = fertig, waehlen = { e ->
            if (e == Ergebnis.GESPRAECH && fragen.isNotEmpty()) gespraech = true else speichern(e)
        })
    } else {
        FrageInhalt(
            fragen[frage],
            frage + 1,
            fragen.size,
            antworten[fragen[frage].id],
            waehlen = { antworten[fragen[frage].id] = it },
            zurueck = { if (frage == 0) gespraech = false else frage-- },
            weiter = { if (frage == fragen.lastIndex) speichern(Ergebnis.GESPRAECH) else frage++ },
        )
    }
}

@Composable
fun AnDerTuerInhalt(t: Tuer, nr: Int, von: Int, zurueck: () -> Unit, waehlen: (Ergebnis) -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(t.adresse, zurueck)
        Column(Modifier.weight(1f).padding(horizontal = 20.dp)) {
            Text("Haus $nr von $von · ${t.klingeln} Klingeln", style = MaterialTheme.typography.bodySmall, color = f.text2)
            Spacer(Modifier.height(6.dp))
            Text("Was ist passiert?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(16.dp))
            Ergebnis.entries.chunked(2).forEach { reihe ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    reihe.forEach { e -> ErgebnisKachel(e, { waehlen(e) }, Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(6.dp))
            Hinweis(
                "Gespeichert wird nur der Status. Keine Namen, keine Meinung. Beim Übertragen fassen wir mindestens 5 Haushalte zusammen.",
                HinweisArt.OK,
            )
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.Center) {
            TextKnopf("Tür überspringen", zurueck)
        }
    }
}

private fun symbol(e: Ergebnis): ImageVector = when (e) {
    Ergebnis.NICHT_GEOEFFNET -> Icons.Outlined.DoorFront
    Ergebnis.GESPRAECH -> Icons.Outlined.ChatBubbleOutline
    Ergebnis.MATERIAL -> Icons.Outlined.Inventory2
    Ergebnis.KEIN_INTERESSE -> Icons.Outlined.Close
}

@Composable
private fun ErgebnisKachel(e: Ergebnis, onClick: () -> Unit, modifier: Modifier) {
    val f = Wahlkampf.farben
    val form = RoundedCornerShape(14.dp)
    Column(
        modifier
            .height(130.dp)
            .clip(form)
            .background(f.flaeche)
            .border(1.dp, f.linie, form)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val (hg, vg) = when (e) {
            Ergebnis.GESPRAECH -> f.rotHell to f.rot
            Ergebnis.MATERIAL -> f.blauHell to f.blau
            else -> f.hintergrund to f.text
        }
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(hg), contentAlignment = Alignment.Center) {
            Icon(symbol(e), null, tint = vg)
        }
        Spacer(Modifier.height(10.dp))
        Text(e.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = f.text)
    }
}

@Composable
fun FrageInhalt(
    frage: Frage,
    nr: Int,
    von: Int,
    gewaehlt: String?,
    waehlen: (String) -> Unit,
    zurueck: () -> Unit,
    weiter: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Gespräch · Frage $nr von $von", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(frage.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Text("Eine Antwort", style = MaterialTheme.typography.bodySmall, color = f.text2, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Gruppe {
                frage.antworten.forEachIndexed { i, a ->
                    if (i > 0) Trenner()
                    Row(
                        Modifier.fillMaxWidth().clickable { waehlen(a) }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(a, color = f.text, modifier = Modifier.weight(1f))
                        Icon(
                            if (a == gewaehlt) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                            null,
                            tint = if (a == gewaehlt) f.rot else f.text2,
                        )
                    }
                }
            }
            if (frage.vonAbteilung) {
                Text("Diese Frage kommt von eurer Abteilung", style = MaterialTheme.typography.bodySmall, color = f.text2, modifier = Modifier.padding(top = 10.dp))
            }
        }
        Row(Modifier.navigationBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RahmenKnopf("Zurück", zurueck, Modifier.weight(1f))
            // Antwort ist freiwillig, also auch ohne Auswahl weiter
            HauptKnopf("Weiter", weiter, Modifier.weight(1f))
        }
    }
}
