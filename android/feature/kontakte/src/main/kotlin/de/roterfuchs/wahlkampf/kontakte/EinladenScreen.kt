package de.roterfuchs.wahlkampf.kontakte

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Einladung
import de.roterfuchs.wahlkampf.data.KontakteRepository
import de.roterfuchs.wahlkampf.data.lokal.Kontakt
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch

@Composable
fun EinladenScreen(repo: KontakteRepository, gliederung: String, fertig: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val einladung by produceState<Result<Einladung>?>(null, gliederung) { value = runCatching { repo.einladen(gliederung) } }

    fun teilen(text: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(i, null))
    }

    EinladenInhalt(
        einladung,
        zurueck = fertig,
        linkTeilen = { teilen("Komm zu uns in die Abteilung: $it") },
        antragTeilen = { teilen(it) },
        fertig = { name, notiz ->
            if (name.isNotBlank() || notiz.isNotBlank()) {
                scope.launch { repo.speichern(Kontakt(name = name.ifBlank { "Eingeladen" }, ort = "Einladung", notiz = notiz.ifBlank { null })) }
            }
            fertig()
        },
    )
}

@Composable
fun EinladenInhalt(
    einladung: Result<Einladung>?,
    zurueck: () -> Unit,
    linkTeilen: (String) -> Unit,
    antragTeilen: (String) -> Unit,
    fertig: (name: String, notiz: String) -> Unit,
) {
    val f = Wahlkampf.farben
    var name by remember { mutableStateOf("") }
    var notiz by remember { mutableStateOf("") }
    val feld = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = f.flaeche,
        unfocusedContainerColor = f.flaeche,
        unfocusedBorderColor = f.linie,
        focusedBorderColor = f.text,
        focusedTextColor = f.text,
        unfocusedTextColor = f.text,
    )
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().imePadding()) {
        Kopfzeile("In die Abteilung einladen", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(
                "Die Person scannt den Code und legt ein Unterstützerkonto an. Mitglied werden kann sie später über einen Link.",
                style = MaterialTheme.typography.bodyMedium,
                color = f.text2,
            )
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val e = einladung?.getOrNull()
                when {
                    einladung == null -> CircularProgressIndicator(Modifier.size(48.dp), color = f.text2)
                    e == null -> Hinweis("Einladung konnte nicht erstellt werden. Ohne Netz geht das leider nicht.", HinweisArt.WARNUNG)
                    else -> QrCode(
                        remember(e.link) { qr(e.link) },
                        Modifier
                            .width(190.dp)
                            .border(1.dp, f.linie, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(12.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            einladung?.getOrNull()?.let { e ->
                Gruppe {
                    Zeile("Link im Messenger teilen", untertitel = "gültig 7 Tage", symbol = Icons.AutoMirrored.Outlined.Send, symbolRot = true, onClick = { linkTeilen(e.link) })
                    Trenner()
                    Zeile("Mitgliedsantrag als Link", untertitel = "für später", symbol = Icons.Outlined.Person, onClick = { antragTeilen(e.antrag) })
                }
                Spacer(Modifier.height(16.dp))
            }
            Text("Name (optional)", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, colors = feld, shape = RoundedCornerShape(8.dp))
            Spacer(Modifier.height(24.dp))
            Text("Notiz für dich (optional)", style = MaterialTheme.typography.labelLarge, color = f.text)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notiz, { notiz = it }, Modifier.fillMaxWidth(), singleLine = true, colors = feld, shape = RoundedCornerShape(8.dp))
        }
        HauptKnopf("Fertig", { fertig(name.trim(), notiz.trim()) }, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp))
    }
}
