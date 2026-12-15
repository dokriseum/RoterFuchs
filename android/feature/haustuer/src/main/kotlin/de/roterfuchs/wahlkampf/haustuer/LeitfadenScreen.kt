package de.roterfuchs.wahlkampf.haustuer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.HaustuerRepository
import de.roterfuchs.wahlkampf.data.Leitfaden
import de.roterfuchs.wahlkampf.design.Abschnitt
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import java.time.LocalDate

@Composable
fun LeitfadenScreen(repo: HaustuerRepository, kampagne: String, zurueck: () -> Unit) {
    val l by produceState<Result<Leitfaden>?>(null) { value = runCatching { repo.leitfaden(kampagne) } }
    val f = Wahlkampf.farben
    when {
        l == null -> Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
            Kopfzeile("Leitfaden", zurueck)
            CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp))
        }
        l!!.isFailure -> Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().padding(horizontal = 20.dp)) {
            Kopfzeile("Leitfaden", zurueck)
            Hinweis("Kein Netz und noch nicht gespeichert. Einmal mit Netz öffnen, dann geht es auch offline.", HinweisArt.WARNUNG)
        }
        else -> LeitfadenInhalt(l!!.getOrThrow(), offline = repo.leitfadenOffline(kampagne), zurueck)
    }
}

@Composable
fun LeitfadenInhalt(l: Leitfaden, offline: Boolean, zurueck: () -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Leitfaden", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (offline) {
                    Text(
                        "ohne Netz verfügbar",
                        style = MaterialTheme.typography.labelSmall,
                        color = f.gruen,
                        modifier = Modifier.border(1.dp, f.gruen.copy(alpha = 0.5f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                l.stand?.let {
                    val d = LocalDate.parse(it)
                    Text("  Stand ${"%02d".format(d.dayOfMonth)}.${"%02d".format(d.monthValue)}.", style = MaterialTheme.typography.labelSmall, color = f.text2)
                }
            }
            Spacer(Modifier.height(12.dp))
            Karte("Einstieg", l.einstieg)
            Spacer(Modifier.height(10.dp))
            Karte("Kernbotschaft", l.kernbotschaft)
            if (l.einwaende.isNotEmpty()) {
                Abschnitt("Wenn jemand sagt …")
                Gruppe {
                    l.einwaende.forEachIndexed { i, e ->
                        if (i > 0) Trenner()
                        var offen by remember { mutableStateOf(false) }
                        Column(Modifier.fillMaxWidth().clickable { offen = !offen }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.satz, fontWeight = FontWeight.SemiBold, color = f.text)
                                    if (!offen) Text("Antwortvorschlag öffnen", style = MaterialTheme.typography.bodySmall, color = f.text2)
                                }
                                Icon(
                                    if (offen) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    null,
                                    tint = f.text2,
                                )
                            }
                            AnimatedVisibility(offen) {
                                Text(e.antwort, style = MaterialTheme.typography.bodyMedium, color = f.text, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
            l.unangenehm?.let {
                Spacer(Modifier.height(14.dp))
                Hinweis(it, HinweisArt.WARNUNG)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Karte(titel: String, text: String) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(f.flaeche).padding(16.dp)) {
        Text(titel, fontWeight = FontWeight.SemiBold, color = f.text)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text2)
    }
}
