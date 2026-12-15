package de.roterfuchs.wahlkampf.mehr

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun KontoScreen(konto: KontoRepository, zurueck: () -> Unit, abmelden: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fehler by remember { mutableStateOf<String?>(null) }
    KontoInhalt(
        fehler,
        zurueck,
        exportieren = {
            scope.launch {
                runCatching { konto.export() }
                    .onSuccess { json ->
                        // gleicher FileProvider wie beim Plakat-Export
                        val datei = File(File(context.cacheDir, "export").apply { mkdirs() }, "meine-daten-${LocalDate.now()}.json")
                        datei.writeText(json)
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".export", datei)
                        val i = Intent(Intent.ACTION_SEND)
                            .setType("application/json")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(i, "Meine Daten"))
                    }
                    .onFailure { fehler = "Export hat nicht geklappt." }
            }
        },
        abmelden = abmelden,
        loeschen = {
            scope.launch {
                runCatching { konto.loeschen() }
                    .onSuccess { abmelden() }
                    .onFailure { fehler = "Löschen hat nicht geklappt." }
            }
        },
    )
}

@Composable
fun KontoInhalt(fehler: String?, zurueck: () -> Unit, exportieren: () -> Unit, abmelden: () -> Unit, loeschen: () -> Unit) {
    val f = Wahlkampf.farben
    var fragen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Konto und Daten", zurueck)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(f.flaeche).padding(16.dp)) {
                Text("Was wir über dich speichern", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = f.text)
                Spacer(Modifier.height(8.dp))
                listOf(
                    "Teilnahmen an Aktionen" to "bis du dich abmeldest",
                    "Standortverlauf" to "nie",
                    "Haustür-Ergebnisse" to "nur zusammengefasst, ohne dich",
                    "Kontakte aus der App" to "nur auf dem Handy",
                ).forEach { (was, wie) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(was, style = MaterialTheme.typography.bodyMedium, color = f.text2, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(12.dp))
                        Text(wie, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = f.text, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Gruppe {
                Zeile("Meine Daten exportieren", untertitel = "als JSON-Datei", symbol = Icons.Outlined.Download, onClick = exportieren)
                Trenner()
                Zeile("Abmelden", symbol = Icons.AutoMirrored.Outlined.Logout, onClick = abmelden)
            }
            Spacer(Modifier.height(12.dp))
            fehler?.let {
                Hinweis(it, HinweisArt.WARNUNG)
                Spacer(Modifier.height(12.dp))
            }
            RahmenKnopf("Konto löschen", { fragen = true }, Modifier.fillMaxWidth(), rot = true)
            Text(
                "Mitgliedsdaten bleiben im Mitgliedernetz. Gelöscht werden deine Teilnahmen und Einstellungen in dieser App.",
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
        }
    }
    if (fragen) {
        AlertDialog(
            onDismissRequest = { fragen = false },
            title = { Text("Konto wirklich löschen?") },
            text = { Text("Das lässt sich nicht rückgängig machen. Vorher exportieren?") },
            confirmButton = {
                TextKnopf("Löschen", rot = true, onClick = {
                    fragen = false
                    loeschen()
                })
            },
            dismissButton = { TextKnopf("Abbrechen", { fragen = false }) },
        )
    }
}
