package de.roterfuchs.wahlkampf.plakate

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.Uebersicht
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun MaterialScreen(repo: PlakatRepository, gliederung: String, darfSperrzonen: Boolean, zurueck: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val u by produceState<Uebersicht?>(null) { value = runCatching { repo.uebersicht(gliederung) }.getOrNull() }
    MaterialInhalt(
        u,
        darfSperrzonen,
        zurueck,
        exportieren = { art -> scope.launch { runCatching { teilen(context, repo.export(gliederung, art), art) } } },
    )
}

private fun teilen(context: Context, daten: ByteArray, art: String) {
    val ordner = File(context.cacheDir, "export").apply { mkdirs() }
    val datei = File(ordner, "plakate-${LocalDate.now()}.$art")
    datei.writeBytes(daten)
    val uri = FileProvider.getUriForFile(context, context.packageName + ".export", datei)
    val senden = Intent(Intent.ACTION_SEND)
        .setType(if (art == "csv") "text/csv" else "application/geo+json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(senden, "Export teilen"))
}

@Composable
fun MaterialInhalt(u: Uebersicht?, darfSperrzonen: Boolean, zurueck: () -> Unit, exportieren: (String) -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Plakate · Übersicht", zurueck)
        if (u == null) {
            CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp))
            return
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(f.flaeche).padding(16.dp)) {
                Text("Material in der Abteilung", fontWeight = FontWeight.SemiBold, color = f.text)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Zahl(u.bestellt, "bestellt")
                    Zahl(u.haengen, "hängen")
                    Zahl(u.uebrig, "übrig")
                }
            }
            if (u.kontingente.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(f.flaeche).padding(16.dp)) {
                    Text("Genehmigtes Kontingent", fontWeight = FontWeight.SemiBold, color = f.text)
                    u.kontingente.forEach { k ->
                        val anteil = if (k.genehmigt == 0) 1f else k.genutzt.toFloat() / k.genehmigt
                        val farbe = if (anteil >= 0.9f) f.gelb else f.gruen
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Text(
                                when (k.art) {
                                    "GROSSFLAECHE" -> "Großflächen (Bezirk)"
                                    "PLAKAT" -> "${k.gliederung} · Plakate"
                                    else -> "${k.gliederung} · ${k.art}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = f.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${k.genutzt} / ${k.genehmigt}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = farbe)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { anteil.coerceAtMost(1f) },
                            color = farbe,
                            trackColor = f.linie,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            drawStopIndicator = {},
                        )
                    }
                }
            }
            u.motivtausch.forEach { t ->
                val ab = LocalDate.parse(t.ab)
                Spacer(Modifier.height(12.dp))
                Hinweis(
                    "Motivtausch ab %02d.%02d.: ${t.alt} wird durch ${t.neu} ersetzt. ${t.betroffen} Plakate stehen auf der Tauschliste.".format(ab.dayOfMonth, ab.monthValue),
                    symbol = Icons.Outlined.Sync,
                )
            }
            Spacer(Modifier.height(12.dp))
            Gruppe {
                Zeile("Nachweis für Ordnungsamt", untertitel = "CSV mit Standort und Datum", symbol = Icons.Outlined.Download, onClick = { exportieren("csv") })
                Trenner()
                Zeile("Als GeoJSON exportieren", untertitel = "für GIS und Bezirksamt", symbol = Icons.Outlined.Download, onClick = { exportieren("geojson") })
                if (darfSperrzonen) {
                    Trenner()
                    // TODO Sperrzonen (PLA-06) fehlen noch komplett
                    Zeile("Sperrzonen pflegen", untertitel = "nur Koordination", symbol = Icons.Outlined.Layers, onClick = { })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Zahl(n: Int, text: String) {
    Column {
        Text("$n", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Wahlkampf.farben.text)
        Text(text, style = MaterialTheme.typography.bodySmall, color = Wahlkampf.farben.text2)
    }
}
