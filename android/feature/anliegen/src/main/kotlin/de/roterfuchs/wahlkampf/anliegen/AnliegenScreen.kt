package de.roterfuchs.wahlkampf.anliegen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.AnliegenKontakt
import de.roterfuchs.wahlkampf.data.AnliegenRepository
import de.roterfuchs.wahlkampf.data.NeuesAnliegen
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.data.themen
import de.roterfuchs.wahlkampf.design.ChipAuswahl
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class Quelle(val text: String) { HAUSTUER("Haustür"), INFOSTAND("Infostand"), VERANSTALTUNG("Veranstaltung") }

val sprachen = listOf("de" to "Deutsch", "tr" to "Türkçe", "ar" to "العربية", "ru" to "Русский", "uk" to "Українська")

private val einwilligungText = mapOf(
    "de" to "Damit wir Ihnen antworten können, speichern wir Ihren Vornamen und einen Kontaktweg. Nur für dieses Anliegen. Nach der Antwort löschen wir die Angaben.",
    "tr" to "Size cevap verebilmemiz için adınızı ve bir iletişim bilginizi kaydediyoruz. Sadece bu konu için. Cevaptan sonra bilgileri siliyoruz.",
    // TODO arabisch, russisch, ukrainisch übersetzen lassen
)

@Composable
fun AnliegenScreen(repo: AnliegenRepository, gliederung: String, quelle: Quelle, zurueck: () -> Unit, gespeichert: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf(quelle) }
    var thema by remember { mutableStateOf(themen.first()) }
    var text by remember { mutableStateOf("") }
    var antwort by remember { mutableStateOf(false) }
    var einwilligung by remember { mutableStateOf<AnliegenKontakt?>(null) }
    var zeigeEinwilligung by remember { mutableStateOf(false) }
    var fehler by remember { mutableStateOf(false) }

    if (zeigeEinwilligung) {
        EinwilligungInhalt(
            zurueck = { zeigeEinwilligung = false },
            fertig = { k ->
                einwilligung = k
                antwort = true
                zeigeEinwilligung = false
            },
        )
        return
    }

    AnliegenInhalt(
        quelle = q,
        thema = thema,
        text = text,
        antwort = antwort,
        fehler = fehler,
        quelleWaehlen = { q = it },
        themaWaehlen = { thema = it },
        textAendern = { text = it },
        antwortAendern = { an ->
            if (an && einwilligung == null) zeigeEinwilligung = true else antwort = an
        },
        zurueck = zurueck,
        speichern = {
            scope.launch {
                val ort = standort(context)
                val n = NeuesAnliegen(gliederung, q.name, thema, text.trim(), ort?.latitude, ort?.longitude, einwilligung?.takeIf { antwort })
                runCatching { repo.aufnehmen(n) }
                    .onSuccess { gespeichert(it?.id) }
                    .onFailure { fehler = true }
            }
        },
    )
}

@Composable
internal fun feldFarben() = Wahlkampf.farben.let { f ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = f.text,
        unfocusedBorderColor = f.linie,
        focusedContainerColor = f.flaeche,
        unfocusedContainerColor = f.flaeche,
        focusedTextColor = f.text,
        unfocusedTextColor = f.text,
    )
}

@Composable
fun AnliegenInhalt(
    quelle: Quelle,
    thema: String,
    text: String,
    antwort: Boolean,
    fehler: Boolean,
    quelleWaehlen: (Quelle) -> Unit,
    themaWaehlen: (String) -> Unit,
    textAendern: (String) -> Unit,
    antwortAendern: (Boolean) -> Unit,
    zurueck: () -> Unit,
    speichern: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("Anliegen aufnehmen", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Wo?", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            ChipAuswahl(Quelle.entries, setOf(quelle), { it.text }, quelleWaehlen)
            Spacer(Modifier.height(16.dp))
            Text("Thema", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            // im Entwurf ein Dropdown mit Unterthemen, reicht erstmal so
            ChipAuswahl(themen, setOf(thema), { it }, themaWaehlen)
            Spacer(Modifier.height(16.dp))
            Text("Was ist das Anliegen?", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                text,
                textAendern,
                Modifier.fillMaxWidth().heightIn(min = 110.dp),
                colors = feldFarben(),
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(Modifier.height(12.dp))
            Hinweis(
                "Ort: nur der Stimmbezirk. Keine Adresse, kein Name, keine Parteipräferenz.",
                HinweisArt.OK,
                symbol = Icons.Outlined.Place,
            )
            Spacer(Modifier.height(12.dp))
            Gruppe {
                Zeile(
                    "Person will über den Stand informiert werden",
                    untertitel = "Kontakt nur mit Einwilligung",
                    pfeil = false,
                    rechts = {
                        Switch(antwort, antwortAendern, colors = SwitchDefaults.colors(checkedTrackColor = f.gruen, checkedThumbColor = Color.White))
                    },
                )
            }
            if (fehler) {
                Spacer(Modifier.height(12.dp))
                Hinweis("Speichern hat nicht geklappt.", HinweisArt.WARNUNG)
            }
        }
        HauptKnopf(
            "Speichern und weiterleiten",
            speichern,
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            aktiv = text.isNotBlank(),
        )
    }
}

@Composable
fun EinwilligungInhalt(
    zurueck: () -> Unit,
    fertig: (AnliegenKontakt) -> Unit,
    sprache: String = "de",
    jetzt: LocalTime = LocalTime.now(),
) {
    val f = Wahlkampf.farben
    var s by remember { mutableStateOf(sprache) }
    var vorname by remember { mutableStateOf("") }
    var kontakt by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("Einwilligung", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            ChipAuswahl(sprachen.map { it.first }, setOf(s), { k -> sprachen.first { it.first == k }.second }, { s = it })
            Spacer(Modifier.height(14.dp))
            Text(einwilligungText[s] ?: einwilligungText.getValue("de"), style = MaterialTheme.typography.bodyLarge, color = f.text)
            Spacer(Modifier.height(16.dp))
            Text("Vorname", style = MaterialTheme.typography.labelLarge, color = f.text)
            OutlinedTextField(vorname, { vorname = it }, Modifier.fillMaxWidth(), singleLine = true, colors = feldFarben(), shape = RoundedCornerShape(10.dp))
            Spacer(Modifier.height(12.dp))
            Text("Telefon oder E-Mail", style = MaterialTheme.typography.labelLarge, color = f.text)
            OutlinedTextField(
                kontakt,
                { kontakt = it },
                Modifier.fillMaxWidth(),
                singleLine = true,
                colors = feldFarben(),
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, if (ok) f.text else f.linie, RoundedCornerShape(12.dp))
                    .clickable { ok = !ok }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(ok, { ok = it }, colors = CheckboxDefaults.colors(checkedColor = f.rot))
                Text("Ich bin einverstanden.", fontWeight = FontWeight.SemiBold, color = f.text)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Schedule, null, tint = f.text2, modifier = Modifier.padding(end = 6.dp))
                Text(
                    "Wird mit Text und Uhrzeit gespeichert: ${jetzt.format(DateTimeFormatter.ofPattern("HH:mm"))} Uhr",
                    style = MaterialTheme.typography.bodySmall,
                    color = f.text2,
                )
            }
        }
        HauptKnopf(
            "Bestätigt, zurück zum Anliegen",
            {
                val weg = if (kontakt.contains('@')) "EMAIL" else "SMS"
                fertig(AnliegenKontakt(vorname.trim(), kontakt.trim(), weg, s, einwilligungText[s] ?: einwilligungText["de"]))
            },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            aktiv = ok && vorname.isNotBlank() && kontakt.isNotBlank(),
        )
    }
}
