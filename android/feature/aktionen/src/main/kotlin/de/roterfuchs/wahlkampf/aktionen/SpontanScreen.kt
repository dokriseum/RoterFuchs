package de.roterfuchs.wahlkampf.aktionen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.NachrichtenRepository
import de.roterfuchs.wahlkampf.data.Ort
import de.roterfuchs.wahlkampf.data.Reichweite
import de.roterfuchs.wahlkampf.data.Spontanaktion
import de.roterfuchs.wahlkampf.data.adresse
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.data.uhrzeit
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class SpontanZustand(
    val schritt: Int = 1,
    val typ: AktionsTyp? = null,
    val ort: Ort? = null,
    val adresse: String? = null,
    val inEinerStunde: Boolean = false,
    val umkreis: Boolean = true,
    val abteilung: Boolean = false,
    val startet: Boolean = false,
    val fehler: Boolean = false,
    val reichweite: Reichweite? = null,
    val uhrzeit: String = "",
)

val spontanTypen = listOf(
    AktionsTyp.PLAKATE to "Plakate hängen oder prüfen",
    AktionsTyp.VERTEILEN to "Flyer, Zeitungen, Give-aways",
    AktionsTyp.INFOSTAND to "Stand ohne lange Planung",
    AktionsTyp.HAUSTUER to "Runde im eigenen Kiez",
)

class SpontanViewModel(
    private val repo: AktionenRepository,
    private val nachrichten: NachrichtenRepository,
    private val gliederung: String,
) : ViewModel() {
    private val _zustand = MutableStateFlow(SpontanZustand())
    val zustand = _zustand.asStateFlow()

    fun typ(t: AktionsTyp) = _zustand.update { it.copy(typ = t, schritt = 2) }
    fun ort(o: Ort, a: String?) = _zustand.update { it.copy(ort = o, adresse = a) }
    fun hier() {
        val ort = _zustand.value.ort ?: return
        _zustand.update { it.copy(schritt = 3, uhrzeit = uhrzeit(Instant.now())) }
        viewModelScope.launch {
            val r = runCatching { nachrichten.reichweite(gliederung, ort) }.getOrNull()
            _zustand.update { it.copy(reichweite = r) }
        }
    }
    fun zurueck(): Boolean {
        if (_zustand.value.schritt == 1) return false
        _zustand.update { it.copy(schritt = it.schritt - 1) }
        return true
    }
    fun wann(spaeter: Boolean) = _zustand.update { it.copy(inEinerStunde = spaeter) }
    fun umkreis(an: Boolean) = _zustand.update { it.copy(umkreis = an) }
    fun abteilung(an: Boolean) = _zustand.update { it.copy(abteilung = an) }

    fun starten(fertig: (String) -> Unit) {
        val z = _zustand.value
        val typ = z.typ ?: return
        val ort = z.ort ?: return
        _zustand.update { it.copy(startet = true, fehler = false) }
        viewModelScope.launch {
            runCatching { repo.spontan(Spontanaktion(gliederung, typ, ort, z.adresse, z.inEinerStunde, z.umkreis, z.abteilung)) }
                .onSuccess { fertig(it.id) }
                .onFailure { _zustand.update { it.copy(startet = false, fehler = true) } }
        }
    }
}

@Composable
fun SpontanScreen(
    repo: AktionenRepository,
    nachrichten: NachrichtenRepository,
    gliederung: String,
    karte: @Composable (Ort?) -> Unit,
    abbrechen: () -> Unit,
    gestartet: (String) -> Unit,
) {
    val vm: SpontanViewModel = viewModel { SpontanViewModel(repo, nachrichten, gliederung) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var darf by remember { mutableStateOf(false) }
    val frage = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> darf = r.values.any { it } }

    LaunchedEffect(z.schritt) {
        if (z.schritt == 2 && !darf) frage.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(darf) {
        if (!darf) return@LaunchedEffect
        val l = standort(context) ?: return@LaunchedEffect
        vm.ort(Ort(l.latitude, l.longitude), adresse(context, l.latitude, l.longitude))
    }

    SpontanInhalt(
        z,
        karte = { karte(z.ort) },
        zurueck = { if (!vm.zurueck()) abbrechen() },
        typ = vm::typ,
        hier = vm::hier,
        wann = vm::wann,
        umkreis = vm::umkreis,
        abteilung = vm::abteilung,
        starten = { vm.starten(gestartet) },
    )
}

@Composable
fun SpontanInhalt(
    z: SpontanZustand,
    karte: @Composable () -> Unit,
    zurueck: () -> Unit,
    typ: (AktionsTyp) -> Unit,
    hier: () -> Unit,
    wann: (Boolean) -> Unit,
    umkreis: (Boolean) -> Unit,
    abteilung: (Boolean) -> Unit,
    starten: () -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Spontanaktion", zurueck)
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i < z.schritt) f.rot else f.linie))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            val frage = when (z.schritt) {
                1 -> "Was machst du?"
                2 -> "Wo?"
                else -> "Wann?"
            }
            Text(frage, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = f.text)
            Spacer(Modifier.height(14.dp))
            when (z.schritt) {
                1 -> spontanTypen.forEach { (t, unter) ->
                    Gruppe(Modifier.padding(bottom = 10.dp)) {
                        Zeile(t.spontanText, untertitel = unter, symbol = t.symbol, symbolRot = true, pfeil = false, onClick = { typ(t) })
                    }
                }
                2 -> {
                    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(14.dp))) { karte() }
                    Spacer(Modifier.height(12.dp))
                    Gruppe {
                        Zeile(z.adresse ?: if (z.ort == null) "Standort wird gesucht …" else "Unbekannte Straße", symbol = Icons.Outlined.LocationOn, pfeil = false)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Den Standort nutzen wir nur für diese Aktion. Kein Verlauf.",
                        style = MaterialTheme.typography.bodySmall,
                        color = f.text2,
                    )
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WannKachel("Jetzt", !z.inEinerStunde, { wann(false) }, Modifier.weight(1f))
                        WannKachel("In 1 Stunde", z.inEinerStunde, { wann(true) }, Modifier.weight(1f))
                    }
                    Text(
                        "Wer bekommt Bescheid?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = f.text,
                        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                    )
                    Gruppe {
                        Zeile(
                            "Mitglieder im Umkreis von 2 km",
                            untertitel = "nur wer Spontan-Hinweise erlaubt hat",
                            pfeil = false,
                            rechts = { Schalter(z.umkreis, umkreis) },
                        )
                        Trenner()
                        Zeile("Ganze Abteilung", pfeil = false, rechts = { Schalter(z.abteilung, abteilung) })
                    }
                    val r = z.reichweite
                    if (r != null && r.ruhezeit) {
                        val abends = if (z.abteilung) r.abteilungAbends else r.umkreisAbends
                        Spacer(Modifier.height(12.dp))
                        Hinweis(
                            "Es ist ${z.uhrzeit} Uhr. Wegen der Ruhezeit (21 bis 8 Uhr) erreicht der Hinweis jetzt nur " +
                                "$abends ${if (abends == 1) "Person" else "Personen"}, die auch abends Nachrichten wollen.",
                            HinweisArt.WARNUNG,
                        )
                    }
                    if (z.fehler) {
                        Spacer(Modifier.height(12.dp))
                        Hinweis("Konnte nicht gestartet werden. Hast du Netz?", HinweisArt.WARNUNG)
                    }
                }
            }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp)) {
            when (z.schritt) {
                2 -> HauptKnopf("Hier", hier, aktiv = z.ort != null)
                3 -> HauptKnopf("Aktion starten", starten, aktiv = !z.startet)
                else -> {}
            }
        }
    }
}

private val AktionsTyp.spontanText
    get() = when (this) {
        AktionsTyp.PLAKATE -> "Plakatieren"
        else -> text
    }

@Composable
private fun Schalter(an: Boolean, aendern: (Boolean) -> Unit) {
    Switch(an, aendern, colors = SwitchDefaults.colors(checkedTrackColor = Wahlkampf.farben.gruen, checkedThumbColor = Color.White))
}

@Composable
private fun WannKachel(text: String, an: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val f = Wahlkampf.farben
    val form = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(form)
            .background(if (an) f.rotHell else f.flaeche)
            .border(if (an) 2.dp else 1.dp, if (an) f.rot else f.linie, form)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = if (an) f.rot else f.text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = f.text)
    }
}

