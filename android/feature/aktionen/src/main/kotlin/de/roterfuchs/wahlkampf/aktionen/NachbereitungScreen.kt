package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.Nachbereitung
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch

@Composable
fun NachbereitungScreen(repo: AktionenRepository, id: String, titel: String, fertig: () -> Unit) {
    val scope = rememberCoroutineScope()
    var n by remember { mutableStateOf<Nachbereitung?>(null) }
    var fehler by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id) {
        runCatching { repo.nachbereitung(id) }.onSuccess { n = it }.onFailure { fehler = "Laden ging nicht." }
    }
    NachbereitungInhalt(titel, n, fehler, { n = it }, zurueck = fertig) {
        val wert = n ?: return@NachbereitungInhalt
        scope.launch {
            runCatching { repo.nachbereiten(id, wert) }
                .onSuccess { fertig() }
                .onFailure { fehler = "Speichern ging nicht. Ist die Aktion schon vorbei?" }
        }
    }
}

@Composable
fun NachbereitungInhalt(
    titel: String,
    n: Nachbereitung?,
    fehler: String?,
    aendern: (Nachbereitung) -> Unit,
    zurueck: () -> Unit,
    speichern: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("Nachbereitung", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(titel, style = MaterialTheme.typography.bodyMedium, color = f.text2)
            Spacer(Modifier.height(12.dp))
            if (n == null) {
                if (fehler != null) Hinweis(fehler, HinweisArt.WARNUNG) else CircularProgressIndicator(color = f.rot)
                return@Column
            }
            if (n.am == null) {
                Hinweis("Vorschlag aus Anmeldungen und Strichliste. Bitte prüfen.", HinweisArt.INFO)
                Spacer(Modifier.height(12.dp))
            }
            Zaehler("Wie viele waren da?", n.teilnehmende, { aendern(n.copy(teilnehmende = (n.teilnehmende + it).coerceAtLeast(0))) })
            Zaehler("Flyer verteilt", n.flyer, { aendern(n.copy(flyer = (n.flyer + it).coerceAtLeast(0))) }, schritt = 10)
            Zaehler("Plakate aufgehängt", n.plakate, { aendern(n.copy(plakate = (n.plakate + it).coerceAtLeast(0))) })
            Zaehler("Gespräche", n.gespraeche, { aendern(n.copy(gespraeche = (n.gespraeche + it).coerceAtLeast(0))) })
            Text("Was war los?", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                n.freitext.orEmpty(),
                { aendern(n.copy(freitext = it)) },
                Modifier.fillMaxWidth().heightIn(min = 100.dp),
                placeholder = { Text("Wetter, Stimmung, was nächstes Mal anders laufen soll") },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = f.flaeche,
                    unfocusedContainerColor = f.flaeche,
                    unfocusedBorderColor = f.linie,
                    focusedBorderColor = f.text,
                    focusedTextColor = f.text,
                    unfocusedTextColor = f.text,
                ),
            )
            // TODO Fotos hochladen
            fehler?.let {
                Spacer(Modifier.height(12.dp))
                Hinweis(it, HinweisArt.WARNUNG)
            }
            Spacer(Modifier.height(16.dp))
        }
        HauptKnopf("Speichern", speichern, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), aktiv = n != null)
    }
}
