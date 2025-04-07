package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.Ausgeliehen
import de.roterfuchs.wahlkampf.data.Genehmigung
import de.roterfuchs.wahlkampf.data.MaterialRepository
import de.roterfuchs.wahlkampf.data.Schicht
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.tagKurz
import de.roterfuchs.wahlkampf.data.wochentag
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

@Composable
fun AktionDetailScreen(
    repo: AktionenRepository,
    id: String,
    zurueck: () -> Unit,
    inKalender: (Aktion) -> Unit,
    angemeldet: (Aktion, Schicht) -> Unit,
    strichliste: (Aktion) -> Unit = {},
    material: MaterialRepository? = null,
    materialAusleihen: () -> Unit = {},
    nachbereiten: (Aktion) -> Unit = {},
) {
    var mitgebracht by remember { mutableStateOf<List<Ausgeliehen>>(emptyList()) }
    var aktion by remember { mutableStateOf<Aktion?>(null) }
    var genehmigung by remember { mutableStateOf<Genehmigung?>(null) }
    var fehler by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(id) {
        runCatching { repo.eine(id) }.onSuccess { aktion = it }.onFailure { fehler = "Aktion nicht gefunden" }
        if (aktion?.typ == AktionsTyp.INFOSTAND) genehmigung = repo.genehmigung(id)
        material?.let { m -> runCatching { m.zurAktion(id) }.onSuccess { mitgebracht = it } }
    }

    AktionDetailInhalt(
        aktion = aktion,
        fehler = fehler,
        zurueck = zurueck,
        inKalender = inKalender,
        anmelden = { s ->
            scope.launch {
                runCatching { repo.anmelden(id, s.id) }
                    .onSuccess { neu ->
                        aktion = neu
                        val meine = neu.schichten.first { it.id == s.id }
                        if (meine.meinStatus == "ANGEMELDET") angemeldet(neu, meine)
                    }
                    .onFailure { fehler = "Anmelden ging nicht, bist du online?" }
            }
        },
        abmelden = { s ->
            scope.launch { runCatching { repo.abmelden(id, s.id) }.onSuccess { aktion = it } }
        },
        genehmigung = genehmigung,
        strichliste = { aktion?.let(strichliste) },
        mitgebracht = mitgebracht,
        materialAusleihen = materialAusleihen,
        nachbereiten = { aktion?.let(nachbereiten) },
    )
}

@Composable
fun AktionDetailInhalt(
    aktion: Aktion?,
    fehler: String?,
    zurueck: () -> Unit,
    inKalender: (Aktion) -> Unit,
    anmelden: (Schicht) -> Unit,
    abmelden: (Schicht) -> Unit,
    genehmigung: Genehmigung? = null,
    strichliste: () -> Unit = {},
    mitgebracht: List<Ausgeliehen> = emptyList(),
    materialAusleihen: () -> Unit = {},
    nachbereiten: () -> Unit = {},
    jetzt: Instant = Instant.now(),
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().navigationBarsPadding()) {
        Kopfzeile(aktion?.typ?.text ?: "", zurueck) {
            if (aktion != null) {
                IconButton(onClick = { inKalender(aktion) }) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "In den Kalender", tint = f.text)
                }
            }
        }
        if (aktion == null) {
            if (fehler != null) Hinweis(fehler, HinweisArt.WARNUNG, Modifier.padding(20.dp))
            else CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(20.dp))
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(aktion.titel, style = MaterialTheme.typography.headlineSmall, color = f.text)
            Spacer(Modifier.height(8.dp))
            if (aktion.sichtbarkeit != Sichtbarkeit.GLIEDERUNG) {
                Marke(aktion.sichtbarkeit.text, gruen = aktion.sichtbarkeit == Sichtbarkeit.OEFFENTLICH)
                Spacer(Modifier.height(12.dp))
            }
            InfoZeile(Icons.Outlined.Schedule, "${tagKurz(aktion.beginn)} · ${zeitraum(aktion.beginn, aktion.ende)}")
            if (aktion.serieId != null) InfoZeile(Icons.Outlined.Repeat, "Jeden ${wochentag(aktion.beginn)}")
            aktion.treffpunkt?.let { InfoZeile(Icons.Outlined.Place, "Treffpunkt: $it") }
                ?: aktion.ortText?.let { InfoZeile(Icons.Outlined.Place, it) }
            aktion.material?.let { InfoZeile(Icons.Outlined.Person, "Material: $it") }
            genehmigung?.let { g ->
                Spacer(Modifier.height(12.dp))
                val bis = g.bis?.let { b -> LocalDate.parse(b).let { " · bis %02d.%02d.".format(it.dayOfMonth, it.monthValue) } } ?: ""
                when (g.status) {
                    "GENEHMIGT" -> Hinweis("Genehmigt · ${g.behoerde}\nAz. ${g.aktenzeichen ?: "?"}$bis", HinweisArt.OK)
                    "BEANTRAGT" -> Hinweis("Genehmigung beantragt bei ${g.behoerde}", HinweisArt.INFO)
                    else -> Hinweis("Nicht genehmigt! Bitte mit der Koordination sprechen.", HinweisArt.WARNUNG)
                }
            }
            val laeuft = !jetzt.isBefore(aktion.beginn.minusSeconds(1800)) && jetzt.isBefore(aktion.ende)
            if (aktion.typ == AktionsTyp.INFOSTAND && aktion.binDabei && laeuft) {
                Spacer(Modifier.height(12.dp))
                HauptKnopf("Strichliste öffnen", strichliste)
            }
            if (aktion.binDabei && jetzt.isAfter(aktion.ende)) {
                Spacer(Modifier.height(12.dp))
                RahmenKnopf("Nachbereiten", nachbereiten, Modifier.fillMaxWidth())
            }
            fehler?.let {
                Spacer(Modifier.height(12.dp))
                Hinweis(it, HinweisArt.WARNUNG)
            }

            Spacer(Modifier.height(20.dp))
            Gruppe {
                Text(
                    "Schichten",
                    style = MaterialTheme.typography.titleMedium,
                    color = f.text,
                    modifier = Modifier.padding(16.dp),
                )
                aktion.schichten.forEachIndexed { i, s ->
                    if (i > 0) Trenner()
                    SchichtZeile(s, anmelden, abmelden)
                }
            }
            if (aktion.typ == AktionsTyp.INFOSTAND || mitgebracht.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Gruppe {
                    Text("Wer bringt was?", style = MaterialTheme.typography.titleMedium, color = f.text, modifier = Modifier.padding(16.dp))
                    mitgebracht.forEach { m ->
                        Zeile(m.name + if (m.anzahl > 1) " (${m.anzahl})" else "", symbol = Icons.Outlined.Inventory2, pfeil = false)
                    }
                    if (mitgebracht.isNotEmpty()) Trenner()
                    Zeile("Material ausleihen", onClick = materialAusleihen)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InfoZeile(symbol: ImageVector, text: String) {
    val f = Wahlkampf.farben
    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(symbol, contentDescription = null, tint = f.text2, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text)
    }
}

@Composable
private fun SchichtZeile(s: Schicht, anmelden: (Schicht) -> Unit, abmelden: (Schicht) -> Unit) {
    val f = Wahlkampf.farben
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(zeitraum(s.beginn, s.ende), style = MaterialTheme.typography.titleMedium, color = f.text)
            val unter = buildString {
                append("${s.angemeldet} von ${s.plaetze}")
                if (s.frei == 0) append(" · voll")
                if (s.warteliste > 0) append(" · ${s.warteliste} warten")
            }
            Text(unter, style = MaterialTheme.typography.bodySmall, color = f.text2)
        }
        when (s.meinStatus) {
            "ANGEMELDET", "WARTELISTE" -> OutlinedButton(onClick = { abmelden(s) }, shape = CircleShape) {
                Text(if (s.meinStatus == "ANGEMELDET") "Abmelden" else "Von Warteliste", color = f.text)
            }
            else -> if (s.frei > 0) {
                Button(
                    onClick = { anmelden(s) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = f.rot, contentColor = Color.White),
                ) { Text("Anmelden") }
            } else {
                OutlinedButton(onClick = { anmelden(s) }, shape = CircleShape) { Text("Warteliste", color = f.text) }
            }
        }
    }
}
