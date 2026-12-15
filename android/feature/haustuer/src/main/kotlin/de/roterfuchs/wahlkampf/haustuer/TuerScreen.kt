package de.roterfuchs.wahlkampf.haustuer

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.AnDerTuer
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

/** Wo man gerade im Haus ist. Türen und Fragen zählen ab 0. */
private sealed interface Schritt {
    data object Zaehlen : Schritt
    data class AnTuer(val tuer: Int) : Schritt
    data class Gespraech(val tuer: Int, val frage: Int) : Schritt
}

/**
 * Ein Haus besuchen: erst zählen, wie viele Haushalte es hat und wie viele
 * aufgemacht haben, dann für jede offene Tür das Ergebnis, bei einem Gespräch
 * mit den Fragen der Kampagne.
 */
@Composable
fun TuerScreen(repo: HaustuerRepository, route: String, tuer: String, fertig: () -> Unit) {
    val r = repo.ausSpeicher(route) ?: return
    val fragen = repo.fragen(r.kampagneId)
    val t = r.tueren.find { it.id == tuer } ?: return
    val nr = r.tueren.indexOf(t) + 1
    val scope = rememberCoroutineScope()
    var schritt by remember { mutableStateOf<Schritt>(Schritt.Zaehlen) }
    var klingeln by remember { mutableIntStateOf(t.klingeln) }
    var geoeffnet by remember { mutableIntStateOf(t.geoeffnet ?: 0) }
    val tueren = remember { mutableStateListOf<AnDerTuer>() }
    // Antworten der Tür, an der man gerade steht
    val antworten = remember { mutableStateMapOf<String, String>() }

    fun speichern() = scope.launch {
        repo.besuchen(route, tuer, Besuch(klingeln, geoeffnet, tueren.toList()))
        fertig()
    }

    fun tuerFertig(e: Ergebnis) {
        tueren += AnDerTuer(e, if (e == Ergebnis.GESPRAECH) antworten.toMap() else emptyMap())
        antworten.clear()
        if (tueren.size == geoeffnet) speichern() else schritt = Schritt.AnTuer(tueren.size)
    }

    fun zurueckZurTuer(i: Int) {
        // die Tür davor nochmal neu erfassen
        while (tueren.size > i) tueren.removeAt(tueren.lastIndex)
        antworten.clear()
        schritt = Schritt.AnTuer(i)
    }

    when (val s = schritt) {
        Schritt.Zaehlen -> HausInhalt(
            t, nr, r.tueren.size, klingeln, geoeffnet,
            klingelnAendern = { klingeln = it.coerceIn(1, MAX_KLINGELN); geoeffnet = geoeffnet.coerceAtMost(klingeln) },
            geoeffnetAendern = { geoeffnet = it.coerceIn(0, klingeln) },
            zurueck = fertig,
            weiter = {
                tueren.clear()
                antworten.clear()
                if (geoeffnet == 0) speichern() else schritt = Schritt.AnTuer(0)
            },
        )
        is Schritt.AnTuer -> AnDerTuerInhalt(
            t.adresse, s.tuer + 1, geoeffnet,
            zurueck = { if (s.tuer == 0) schritt = Schritt.Zaehlen else zurueckZurTuer(s.tuer - 1) },
            waehlen = { e -> if (e == Ergebnis.GESPRAECH && fragen.isNotEmpty()) schritt = Schritt.Gespraech(s.tuer, 0) else tuerFertig(e) },
        )
        is Schritt.Gespraech -> FrageInhalt(
            fragen[s.frage],
            "Tür ${s.tuer + 1} · Frage ${s.frage + 1} von ${fragen.size}",
            antworten[fragen[s.frage].id],
            waehlen = { antworten[fragen[s.frage].id] = it },
            zurueck = { if (s.frage == 0) schritt = Schritt.AnTuer(s.tuer) else schritt = s.copy(frage = s.frage - 1) },
            weiter = { if (s.frage == fragen.lastIndex) tuerFertig(Ergebnis.GESPRAECH) else schritt = s.copy(frage = s.frage + 1) },
        )
    }
}

// so groß ist auch in der Platte kein Eingang
private const val MAX_KLINGELN = 200

@Composable
fun HausInhalt(
    t: Tuer,
    nr: Int,
    von: Int,
    klingeln: Int,
    geoeffnet: Int,
    klingelnAendern: (Int) -> Unit,
    geoeffnetAendern: (Int) -> Unit,
    zurueck: () -> Unit,
    weiter: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(t.adresse, zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Haus $nr von $von", style = MaterialTheme.typography.bodySmall, color = f.text2)
            Spacer(Modifier.height(8.dp))
            Text("Wer hat aufgemacht?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(16.dp))
            Menge("Haushalte im Haus", "Klingeln am Schild zählen", klingeln, klingelnAendern, minimum = 1)
            Spacer(Modifier.height(12.dp))
            Menge("Davon aufgemacht", "0, wenn niemand da war", geoeffnet, geoeffnetAendern, maximum = klingeln)
            Spacer(Modifier.height(16.dp))
            Hinweis(
                "Gespeichert werden nur Zahlen. Keine Namen, keine Wohnung. Beim Übertragen fassen wir mindestens 5 Haushalte zusammen.",
                HinweisArt.OK,
            )
        }
        Column(Modifier.navigationBarsPadding().padding(20.dp)) {
            HauptKnopf(if (geoeffnet == 0) "Speichern, niemand da" else "Weiter zu Tür 1 von $geoeffnet", weiter)
            Spacer(Modifier.height(4.dp))
            TextKnopf("Haus überspringen", zurueck, Modifier.fillMaxWidth())
        }
    }
}

/** Zahl mit Minus und Plus, Knöpfe groß genug für den Daumen */
@Composable
private fun Menge(titel: String, hilfe: String, wert: Int, aendern: (Int) -> Unit, minimum: Int = 0, maximum: Int = Int.MAX_VALUE) {
    val f = Wahlkampf.farben
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(f.flaeche)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = f.text)
            Text(hilfe, style = MaterialTheme.typography.bodySmall, color = f.text2)
        }
        MengenKnopf(Icons.Outlined.Remove, "weniger", wert > minimum) { aendern(wert - 1) }
        Text(
            "$wert",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = f.text,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center,
        )
        MengenKnopf(Icons.Outlined.Add, "mehr", wert < maximum) { aendern(wert + 1) }
    }
}

@Composable
private fun MengenKnopf(symbol: ImageVector, text: String, aktiv: Boolean, onClick: () -> Unit) {
    val f = Wahlkampf.farben
    Surface(
        onClick = onClick,
        enabled = aktiv,
        shape = CircleShape,
        color = f.flaeche,
        border = BorderStroke(1.dp, if (aktiv) f.linie else f.linie.copy(alpha = 0.4f)),
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(symbol, text, tint = if (aktiv) f.text else f.text2.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun AnDerTuerInhalt(adresse: String, nr: Int, von: Int, zurueck: () -> Unit, waehlen: (Ergebnis) -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(adresse, zurueck)
        Column(Modifier.weight(1f).padding(horizontal = 20.dp)) {
            Text("Tür $nr von $von", style = MaterialTheme.typography.bodySmall, color = f.text2)
            Spacer(Modifier.height(8.dp))
            Text("Was ist passiert?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(16.dp))
            Gruppe {
                Ergebnis.entries.forEachIndexed { i, e ->
                    if (i > 0) Trenner()
                    ErgebnisZeile(e) { waehlen(e) }
                }
            }
            Text(
                "Nach „Gespräch“ kommen die Fragen der Kampagne.",
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp),
            )
        }
    }
}

private fun symbol(e: Ergebnis): ImageVector = when (e) {
    Ergebnis.GESPRAECH -> Icons.Outlined.ChatBubbleOutline
    Ergebnis.MATERIAL -> Icons.Outlined.Inventory2
    Ergebnis.KEIN_INTERESSE -> Icons.Outlined.Close
}

@Composable
private fun ErgebnisZeile(e: Ergebnis, onClick: () -> Unit) {
    val f = Wahlkampf.farben
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).border(1.dp, f.linie, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(symbol(e), null, tint = if (e == Ergebnis.GESPRAECH) f.rot else f.text)
        }
        Spacer(Modifier.width(16.dp))
        Text(e.text, style = MaterialTheme.typography.titleMedium, color = f.text, modifier = Modifier.weight(1f))
    }
}

@Composable
fun FrageInhalt(
    frage: Frage,
    titel: String,
    gewaehlt: String?,
    waehlen: (String) -> Unit,
    zurueck: () -> Unit,
    weiter: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(titel, zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(frage.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Text("Eine Antwort", style = MaterialTheme.typography.bodySmall, color = f.text2, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Gruppe {
                frage.antworten.forEachIndexed { i, a ->
                    if (i > 0) Trenner()
                    Row(
                        Modifier.fillMaxWidth().clickable { waehlen(a) }.padding(horizontal = 16.dp, vertical = 16.dp),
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
                Text("Diese Frage kommt von eurer Abteilung", style = MaterialTheme.typography.bodySmall, color = f.text2, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Row(Modifier.navigationBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RahmenKnopf("Zurück", zurueck, Modifier.weight(1f))
            // Antwort ist freiwillig, also auch ohne Auswahl weiter
            HauptKnopf("Weiter", weiter, Modifier.weight(1f))
        }
    }
}
