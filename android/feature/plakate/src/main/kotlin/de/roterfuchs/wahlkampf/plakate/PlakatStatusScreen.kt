package de.roterfuchs.wahlkampf.plakate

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.StatusErgebnis
import de.roterfuchs.wahlkampf.data.berlin
import de.roterfuchs.wahlkampf.data.uhrzeit
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class StatusZustand(
    val plakat: Plakat? = null,
    val motiv: Motiv? = null,
    val meldung: String? = null,
    val meldungArt: HinweisArt = HinweisArt.OK,
)

class StatusViewModel(private val repo: PlakatRepository, private val id: String, neu: Boolean) : ViewModel() {
    private val _zustand = MutableStateFlow(
        StatusZustand(meldung = if (neu) "Gespeichert. Das Plakat ist für deine Abteilung sichtbar." else null),
    )
    val zustand = _zustand.asStateFlow()

    init {
        viewModelScope.launch {
            val p = runCatching { repo.eins(id) }.getOrNull()
            val m = runCatching { repo.motive() }.getOrDefault(emptyList()).find { it.id == p?.motivId }
            _zustand.update { it.copy(plakat = p, motiv = m) }
        }
    }

    fun aendern(s: PlakatStatus) = viewModelScope.launch {
        val alt = _zustand.value.plakat ?: return@launch
        when (val e = repo.status(id, s)) {
            is StatusErgebnis.Gespeichert -> _zustand.update { it.copy(plakat = e.plakat, meldung = null) }
            is StatusErgebnis.Gemerkt -> _zustand.update {
                it.copy(plakat = alt.copy(status = s), meldung = "Kein Netz. Wird übertragen, sobald du online bist.", meldungArt = HinweisArt.INFO)
            }
            is StatusErgebnis.Konflikt -> _zustand.update {
                it.copy(
                    plakat = e.aktuell,
                    meldung = "Jemand hat das Plakat um ${uhrzeit(e.aktuell.statusAm)} schon als „${e.aktuell.status.text}“ gemeldet.",
                    meldungArt = HinweisArt.WARNUNG,
                )
            }
        }
    }
}

@Composable
fun PlakatStatusScreen(repo: PlakatRepository, id: String, neu: Boolean, zurueck: () -> Unit) {
    val vm: StatusViewModel = viewModel { StatusViewModel(repo, id, neu) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    StatusInhalt(
        z,
        karte = { p -> PlakatKarte(listOf(p), Modifier.fillMaxSize(), mitte = LatLng(p.lat, p.lon), zoom = 16.0) },
        aendern = vm::aendern,
        zurueck = zurueck,
    )
}

private val datum = DateTimeFormatter.ofPattern("d.M.")

@Composable
fun StatusInhalt(z: StatusZustand, karte: @Composable (Plakat) -> Unit, aendern: (PlakatStatus) -> Unit, zurueck: () -> Unit) {
    val f = Wahlkampf.farben
    val p = z.plakat
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile(if (p != null) "Plakat #${p.nummer}" else "Plakat", zurueck)
        if (p == null) {
            CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp))
            return
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            z.meldung?.let {
                Hinweis(it, z.meldungArt)
                Spacer(Modifier.height(12.dp))
            }
            Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))) { karte(p) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.status.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = farbe(p.status),
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(f.flaeche).padding(horizontal = 6.dp, vertical = 2.dp),
                )
                z.motiv?.let { Text(it.name, style = MaterialTheme.typography.labelMedium, color = f.text2) }
                Text("${p.format.text} · ${p.traeger.text}", style = MaterialTheme.typography.labelMedium, color = f.text2)
            }
            Spacer(Modifier.height(8.dp))
            val wann = p.gesetztAm.atZone(berlin).toLocalDate()
            val geprueft = if (p.statusAm.atZone(berlin).toLocalDate() == LocalDate.now(berlin)) "heute" else datum.format(p.statusAm.atZone(berlin))
            Text(
                buildString {
                    append("Gesetzt am ${datum.format(wann)}")
                    p.gesetztVonName?.let { append(" von ${it.substringBefore(' ')}") }
                    append(" · zuletzt geprüft $geprueft")
                },
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
            )
            Spacer(Modifier.height(18.dp))
            Text("Status ändern", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = f.text)
            Spacer(Modifier.height(10.dp))
            val alle = PlakatStatus.entries.chunked(2)
            alle.forEach { reihe ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    reihe.forEach { s -> StatusKachel(s, s == p.status, { aendern(s) }, Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp)) { HauptKnopf("Fertig", zurueck) }
    }
}

@Composable
private fun farbe(s: PlakatStatus): Color {
    val f = Wahlkampf.farben
    return when (s) {
        PlakatStatus.HAENGT -> f.gruen
        PlakatStatus.BESCHAEDIGT -> f.gelb
        PlakatStatus.ENTWENDET -> f.rot
        PlakatStatus.ABGEHAENGT -> f.blau
    }
}

private fun symbol(s: PlakatStatus): ImageVector = when (s) {
    PlakatStatus.HAENGT -> Icons.Outlined.CheckCircle
    PlakatStatus.BESCHAEDIGT -> Icons.Outlined.WarningAmber
    PlakatStatus.ENTWENDET -> Icons.Outlined.Close
    PlakatStatus.ABGEHAENGT -> Icons.Outlined.Delete
}

@Composable
private fun StatusKachel(s: PlakatStatus, an: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val f = Wahlkampf.farben
    val form = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(form)
            .background(if (an) f.gruenHell else f.flaeche)
            .border(if (an) 2.dp else 1.dp, if (an) f.gruen else f.linie, form)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(symbol(s), null, tint = farbe(s), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(s.text, style = MaterialTheme.typography.labelLarge, color = f.text)
    }
}
