package de.roterfuchs.wahlkampf.start

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.GastAnmeldung
import de.roterfuchs.wahlkampf.data.tagKurz
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch

// ohne Konto wissen wir die Abteilung nicht. Für die Demo fest, später kommt sie aus dem Link (QR am Stand)
private const val DEMO_ABTEILUNG = "00000000-0000-0000-0000-000000001111"

@Composable
fun OhneKontoScreen(aktionen: AktionenRepository, zurueck: () -> Unit) {
    val liste by produceState<List<Aktion>?>(null) { value = runCatching { aktionen.oeffentliche(DEMO_ABTEILUNG) }.getOrDefault(emptyList()) }
    var gewaehlt by remember { mutableStateOf<Aktion?>(null) }
    var gesendet by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    OhneKontoInhalt(
        liste.orEmpty(),
        gewaehlt,
        gesendet,
        waehlen = { gewaehlt = it },
        anmelden = { vorname, kontakt ->
            val a = gewaehlt ?: return@OhneKontoInhalt
            // freie Schicht nehmen, sonst die erste
            val s = a.schichten.firstOrNull { it.frei > 0 } ?: a.schichten.first()
            scope.launch { gesendet = runCatching { aktionen.alsGastAnmelden(GastAnmeldung(s.id, vorname, kontakt, true)) }.isSuccess }
        },
        zurueck = zurueck,
    )
}

@Composable
fun OhneKontoInhalt(
    liste: List<Aktion>,
    gewaehlt: Aktion?,
    gesendet: Boolean?,
    waehlen: (Aktion?) -> Unit,
    anmelden: (String, String) -> Unit,
    zurueck: () -> Unit,
) {
    val f = Wahlkampf.farben
    var leicht by remember { mutableStateOf(false) }
    var vorname by remember { mutableStateOf("") }
    var kontakt by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    val feld = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = f.text,
        unfocusedBorderColor = f.linie,
        focusedContainerColor = f.flaeche,
        unfocusedContainerColor = f.flaeche,
        focusedTextColor = f.text,
        unfocusedTextColor = f.text,
    )
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("Mitmachen ohne Konto", { if (gewaehlt != null) waehlen(null) else zurueck() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Gruppe {
                Zeile(
                    "Leichte Sprache",
                    pfeil = false,
                    rechts = { Switch(leicht, { leicht = it }, colors = SwitchDefaults.colors(checkedTrackColor = f.gruen, checkedThumbColor = Color.White)) },
                )
            }
            Spacer(Modifier.height(12.dp))
            if (gewaehlt == null) {
                Text(
                    if (leicht) "Wo willst du helfen? Tippe auf eine Aktion." else "Öffentliche Aktionen in den nächsten 30 Tagen",
                    style = MaterialTheme.typography.bodyMedium,
                    color = f.text2,
                )
                Spacer(Modifier.height(8.dp))
                Gruppe {
                    liste.forEach { a -> Zeile(a.titel, untertitel = "${tagKurz(a.beginn)}, ${zeitraum(a.beginn, a.ende)}", onClick = { waehlen(a) }) }
                    if (liste.isEmpty()) Zeile("Gerade nichts geplant", pfeil = false)
                }
                return@Column
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(f.flaeche).padding(16.dp)) {
                Text(gewaehlt.titel, fontWeight = FontWeight.SemiBold, color = f.text)
                Text("${tagKurz(gewaehlt.beginn)}, ${zeitraum(gewaehlt.beginn, gewaehlt.ende)}" + (gewaehlt.ortText?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = f.text2)
            }
            if (gesendet == true) {
                Spacer(Modifier.height(16.dp))
                Hinweis(
                    if (leicht) "Danke! Wir haben dir eine Nachricht geschickt. Tippe dort auf den Link. Dann bist du dabei."
                    else "Fast geschafft. Bitte bestätige über den Link in der Nachricht, die wir dir geschickt haben.",
                    HinweisArt.OK,
                )
                return@Column
            }
            Spacer(Modifier.height(16.dp))
            Text("Vorname", style = MaterialTheme.typography.labelLarge, color = f.text)
            OutlinedTextField(vorname, { vorname = it }, Modifier.fillMaxWidth(), singleLine = true, colors = feld, shape = RoundedCornerShape(10.dp))
            Spacer(Modifier.height(12.dp))
            Text("E-Mail oder Telefon", style = MaterialTheme.typography.labelLarge, color = f.text)
            OutlinedTextField(
                kontakt,
                { kontakt = it },
                Modifier.fillMaxWidth(),
                singleLine = true,
                colors = feld,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (leicht) {
                    "Wir schicken dir einen Link. Tippe darauf. Dann bist du angemeldet. Nach 30 Tagen löschen wir deinen Namen wieder."
                } else {
                    "Wir schicken dir einen Link. Erst wenn du darauf tippst, bist du angemeldet. 30 Tage nach der Aktion löschen wir deine Angaben automatisch."
                },
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.clickable { ok = !ok }, verticalAlignment = Alignment.Top) {
                Checkbox(ok, { ok = it }, colors = CheckboxDefaults.colors(checkedColor = f.rot))
                Text(
                    if (leicht) "Die Ansprechperson darf mich wegen dieser Aktion anrufen oder anschreiben."
                    else "Ich bin einverstanden, dass die Ansprechperson mich für diese Aktion kontaktiert.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = f.text,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            if (gesendet == false) Hinweis("Das hat nicht geklappt. Hast du Internet?", HinweisArt.WARNUNG)
        }
        if (gewaehlt != null && gesendet != true) {
            Column(Modifier.navigationBarsPadding().padding(20.dp)) {
                HauptKnopf("Anmelden", { anmelden(vorname, kontakt) }, aktiv = ok && vorname.isNotBlank() && kontakt.length >= 5)
            }
        }
    }
}

