package de.roterfuchs.wahlkampf.kontakte

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Feld
import de.roterfuchs.wahlkampf.data.Visitenkarte
import de.roterfuchs.wahlkampf.data.vcard
import de.roterfuchs.wahlkampf.design.Ecken
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.Schalter
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

@Composable
fun VisitenkarteInhalt(
    karte: Visitenkarte,
    aendern: (Visitenkarte) -> Unit,
    zurueck: () -> Unit,
    teilen: () -> Unit,
) {
    val f = Wahlkampf.farben
    var bearbeiten by remember { mutableStateOf<Feld?>(null) }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Meine Visitenkarte", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("So sieht dein Gegenüber die Karte", style = MaterialTheme.typography.bodySmall, color = f.text2)
            Spacer(Modifier.height(8.dp))
            // Vorschau als ruhige Karte, Rot nur als schmaler Streifen links
            val form = RoundedCornerShape(Ecken.gross)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(form)
                    .background(f.flaeche)
                    .border(1.dp, f.linie, form)
                    .height(IntrinsicSize.Min),
            ) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(f.rot))
                Column(Modifier.padding(16.dp)) {
                    Text(karte.name, style = MaterialTheme.typography.headlineSmall, color = f.text)
                    listOfNotNull(karte.sichtbar(Feld.FUNKTION), karte.sichtbar(Feld.GLIEDERUNG)).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = f.text)
                    }
                    listOfNotNull(karte.sichtbar(Feld.EMAIL), karte.sichtbar(Feld.TELEFON), karte.sichtbar(Feld.THEMEN)?.let { "Themen: $it" })
                        .joinToString(" · ")
                        .takeIf { it.isNotEmpty() }
                        ?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = f.text2, modifier = Modifier.padding(top = 4.dp)) }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Was andere sehen dürfen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(8.dp))
            Gruppe {
                Zeile("Name", untertitel = "immer sichtbar", pfeil = false, rechts = { Icon(Icons.Outlined.Lock, null, tint = f.text2) })
                Feld.entries.forEach { feld ->
                    Trenner()
                    val an = feld in karte.frei
                    Zeile(
                        feld.text,
                        untertitel = karte.werte[feld]?.takeIf { it.isNotBlank() } ?: "antippen zum Eintragen",
                        pfeil = false,
                        onClick = { bearbeiten = feld },
                        rechts = {
                            Schalter(
                                an,
                                { aendern(karte.copy(frei = if (it) karte.frei + feld else karte.frei - feld)) },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        HauptKnopf("Karte teilen", teilen, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp))
    }

    bearbeiten?.let { feld ->
        var wert by remember(feld) { mutableStateOf(karte.werte[feld].orEmpty()) }
        AlertDialog(
            onDismissRequest = { bearbeiten = null },
            title = { Text(feld.text) },
            text = { OutlinedTextField(wert, { wert = it }, singleLine = true) },
            confirmButton = {
                TextKnopf("Übernehmen", betont = true, onClick = {
                    aendern(karte.copy(werte = karte.werte + (feld to wert.trim())))
                    bearbeiten = null
                })
            },
            dismissButton = { TextKnopf("Abbrechen", { bearbeiten = null }) },
        )
    }
}

@Composable
fun TeilenInhalt(karte: Visitenkarte, fertig: () -> Unit) {
    val f = Wahlkampf.farben
    val matrix = remember(karte) { qr(vcard(karte)) }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Visitenkarte teilen", fertig)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            QrCode(
                matrix,
                Modifier
                    .width(240.dp)
                    .border(1.dp, f.linie, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(16.dp),
            )
            Spacer(Modifier.height(20.dp))
            Text("Zum Scannen hinhalten", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(8.dp))
            Text(
                "Klappt mit jeder Kamera-App, auch ohne unsere App. Dein Gegenüber bekommt eine Kontaktkarte (vCard).",
                style = MaterialTheme.typography.bodyMedium,
                color = f.text2,
                textAlign = TextAlign.Center,
            )
            // TODO gegenseitiger Austausch in der App (NET-03), NFC (NET-04)
        }
        RahmenKnopf("Fertig", fertig, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp))
    }
}
