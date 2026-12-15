package de.roterfuchs.wahlkampf.haustuer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.HaustuerRepository
import de.roterfuchs.wahlkampf.data.Kampagne
import de.roterfuchs.wahlkampf.data.RouteKurz
import de.roterfuchs.wahlkampf.design.Abschnitt
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WahlZustand(
    val laedt: Boolean = true,
    val kampagne: Kampagne? = null,
    val routen: List<RouteKurz> = emptyList(),
    val gewaehlt: String? = null,
    val fehler: Boolean = false,
)

class RouteWaehlenViewModel(private val repo: HaustuerRepository, private val gliederung: String) : ViewModel() {
    private val _zustand = MutableStateFlow(WahlZustand())
    val zustand = _zustand.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                // TODO mehrere Kampagnen gleichzeitig, bisher gibt es nur eine
                val k = repo.kampagnen(gliederung).firstOrNull()
                k to (k?.let { repo.routen(it.id, gliederung) } ?: emptyList())
            }.onSuccess { (k, r) ->
                _zustand.update { it.copy(laedt = false, kampagne = k, routen = r, gewaehlt = r.firstOrNull { x -> x.erledigt < x.haushalte }?.id) }
            }.onFailure { _zustand.update { it.copy(laedt = false, fehler = true) } }
        }
    }

    fun waehlen(id: String) = _zustand.update { it.copy(gewaehlt = id) }
}

@Composable
fun RouteWaehlenScreen(repo: HaustuerRepository, gliederung: String, zurueck: () -> Unit, leitfaden: (String) -> Unit, starten: (String) -> Unit) {
    val vm: RouteWaehlenViewModel = viewModel { RouteWaehlenViewModel(repo, gliederung) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    RouteWaehlenInhalt(z, zurueck, vm::waehlen, { z.kampagne?.let { leitfaden(it.id) } }, { z.gewaehlt?.let(starten) })
}

@Composable
fun RouteWaehlenInhalt(z: WahlZustand, zurueck: () -> Unit, waehlen: (String) -> Unit, leitfaden: () -> Unit, starten: () -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Haustür", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (z.laedt) CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp))
            if (z.fehler) Hinweis("Kampagne konnte nicht geladen werden.", HinweisArt.WARNUNG)
            if (!z.laedt && !z.fehler && z.kampagne == null) Hinweis("Gerade läuft keine Haustür-Kampagne.")
            z.kampagne?.let { k ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(f.flaeche).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Kampagne Landesverband",
                            style = MaterialTheme.typography.labelSmall,
                            color = f.blau,
                            modifier = Modifier.border(1.dp, f.blau.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                        k.bis?.let {
                            val d = LocalDate.parse(it)
                            Text("  bis ${d.dayOfMonth}.${"%02d".format(d.monthValue)}.", style = MaterialTheme.typography.labelSmall, color = f.text2)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(k.titel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = f.text)
                    k.beschreibung?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = f.text2) }
                }
                Abschnitt("Deine Laufroute")
                Gruppe {
                    z.routen.forEach { r ->
                        val an = r.id == z.gewaehlt
                        Box(if (an) Modifier.border(2.dp, f.gruen, RoundedCornerShape(12.dp)) else Modifier) {
                            Zeile(
                                r.name,
                                untertitel = "${r.haushalte} Haushalte · " +
                                    if (r.team.isEmpty()) "noch frei" else "Team " + r.team.joinToString(" und ") { it.substringBefore(' ') },
                                symbol = Icons.Outlined.Route,
                                onClick = { waehlen(r.id) },
                                rechts = if (an) {
                                    { Icon(Icons.Outlined.CheckCircle, null, tint = f.gruen) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                RahmenKnopf("Leitfaden lesen", leitfaden)
            }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp)) {
            HauptKnopf("Route starten", starten, aktiv = z.gewaehlt != null)
        }
    }
}
