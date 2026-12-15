package de.roterfuchs.wahlkampf

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import de.roterfuchs.wahlkampf.aktionen.AktionDetailScreen
import de.roterfuchs.wahlkampf.aktionen.AktionenScreen
import de.roterfuchs.wahlkampf.aktionen.AngemeldetScreen
import de.roterfuchs.wahlkampf.aktionen.MaterialAusleihenScreen
import de.roterfuchs.wahlkampf.aktionen.NachbereitungScreen
import de.roterfuchs.wahlkampf.aktionen.SpontanScreen
import de.roterfuchs.wahlkampf.aktionen.StrichlisteScreen
import de.roterfuchs.wahlkampf.aktionen.WahlkreisScreen
import de.roterfuchs.wahlkampf.aktionen.buchstabe
import de.roterfuchs.wahlkampf.anliegen.AnliegenScreen
import de.roterfuchs.wahlkampf.anliegen.Quelle
import de.roterfuchs.wahlkampf.anliegen.WeiterleitenScreen
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.design.Tab
import de.roterfuchs.wahlkampf.design.TabLeiste
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.haustuer.LaufrouteScreen
import de.roterfuchs.wahlkampf.haustuer.LeitfadenScreen
import de.roterfuchs.wahlkampf.haustuer.RouteWaehlenScreen
import de.roterfuchs.wahlkampf.haustuer.TuerScreen
import de.roterfuchs.wahlkampf.heute.HeuteScreen
import de.roterfuchs.wahlkampf.kontakte.EinladenScreen
import de.roterfuchs.wahlkampf.kontakte.KontakteScreen
import de.roterfuchs.wahlkampf.kontakte.VisitenkarteScreen
import de.roterfuchs.wahlkampf.kontakte.VisitenkarteTeilenScreen
import de.roterfuchs.wahlkampf.mehr.AbgleichScreen
import de.roterfuchs.wahlkampf.mehr.BenachrichtigungenScreen
import de.roterfuchs.wahlkampf.mehr.KontoScreen
import de.roterfuchs.wahlkampf.mehr.MehrInhalt
import de.roterfuchs.wahlkampf.orte.BewertenScreen
import de.roterfuchs.wahlkampf.orte.Entwurf
import de.roterfuchs.wahlkampf.orte.StandorteScreen
import de.roterfuchs.wahlkampf.plakate.AbhaengenScreen
import de.roterfuchs.wahlkampf.plakate.MaterialScreen
import de.roterfuchs.wahlkampf.plakate.PlakatKarte
import de.roterfuchs.wahlkampf.plakate.PlakatKarteScreen
import de.roterfuchs.wahlkampf.plakate.PlakatSetzenScreen
import de.roterfuchs.wahlkampf.plakate.PlakatStatusScreen
import de.roterfuchs.wahlkampf.plakate.Punkt
import de.roterfuchs.wahlkampf.plakate.Punktkarte
import de.roterfuchs.wahlkampf.plakate.Waerme
import de.roterfuchs.wahlkampf.plakate.Waermekarte
import de.roterfuchs.wahlkampf.start.AnmeldungScreen
import de.roterfuchs.wahlkampf.start.GliederungScreen
import de.roterfuchs.wahlkampf.start.OhneKontoScreen
import de.roterfuchs.wahlkampf.start.spracheWaehlen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.maplibre.android.geometry.LatLng

@Serializable object AnmeldungZiel
@Serializable object GliederungZiel
@Serializable object HeuteZiel
@Serializable object KarteZiel
@Serializable object AktionenZiel
@Serializable object KontakteZiel
@Serializable object MehrZiel
@Serializable object PlakatSetzenZiel
@Serializable object SpontanZiel
@Serializable object AbhaengenZiel
@Serializable object MaterialZiel
@Serializable object HaustuerZiel
@Serializable data class LaufrouteZiel(val id: String)
@Serializable data class TuerZiel(val route: String, val tuer: String)
@Serializable data class LeitfadenZiel(val kampagne: String)
@Serializable data class PlakatZiel(val id: String, val neu: Boolean = false)
@Serializable data class AktionZiel(val id: String)
@Serializable data class AngemeldetZiel(val aktion: String, val schicht: String)
@Serializable data class StrichlisteZiel(val aktion: String)
@Serializable data class MaterialAusleihenZiel(val aktion: String? = null)
@Serializable data class AnliegenZiel(val quelle: Quelle = Quelle.HAUSTUER)
@Serializable data class WeiterleitenZiel(val id: String)
@Serializable object AbgleichZiel
@Serializable object VisitenkarteZiel
@Serializable object TeilenZiel
@Serializable object EinladenZiel
@Serializable object BenachrichtigungenZiel
@Serializable object KontoZiel
@Serializable object StandorteZiel
@Serializable object WahlkreisZiel
// lat/lon als Text, Double? kann Navigation 2.8 nicht
@Serializable data class BewertenZiel(val name: String? = null, val lat: String? = null, val lon: String? = null, val typ: OrtTyp = OrtTyp.INFOSTAND)
@Serializable data class NachbereitungZiel(val aktion: String, val titel: String)

private val tabs = listOf(
    Triple(R.string.tab_heute, Icons.Outlined.Home, HeuteZiel),
    Triple(R.string.tab_karte, Icons.Outlined.Map, KarteZiel),
    Triple(R.string.tab_aktionen, Icons.Outlined.CalendarMonth, AktionenZiel),
    Triple(R.string.tab_kontakte, Icons.Outlined.Groups, KontakteZiel),
    Triple(R.string.tab_mehr, Icons.Outlined.MoreHoriz, MehrZiel),
)

// gefüllt nur für den gewählten Tab, so sieht man ohne Farbe, wo man ist
private val tabsGewaehlt = listOf(Icons.Filled.Home, Icons.Filled.Map, Icons.Filled.CalendarMonth, Icons.Filled.Groups, Icons.Filled.MoreHoriz)

@Composable
fun WahlkampfApp(container: AppContainer) {
    val angemeldet by container.sitzung.angemeldet.collectAsState()
    var ohneKonto by rememberSaveable { mutableStateOf(false) }
    if (!angemeldet) {
        if (ohneKonto) {
            BackHandler { ohneKonto = false }
            OhneKontoScreen(container.aktionen, zurueck = { ohneKonto = false })
        } else {
            AnmeldungScreen(container.anmeldung, container.demo, ohneKonto = { ohneKonto = true })
        }
        return
    }

    val nav = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val eintrag by nav.currentBackStackEntryAsState()
    val aktiv = tabs.indexOfFirst { (_, _, ziel) -> eintrag?.destination?.hasRoute(ziel::class) == true }
    val start: Any = if (container.sitzung.gliederungId == null) GliederungZiel else HeuteZiel
    val gliederung = container.sitzung.gliederungId.orEmpty()
    val ich by produceState<Ich?>(null, angemeldet) { value = runCatching { container.konto.ich() }.getOrNull() }
    val wartend by container.abgleich.ausstehend.collectAsState(emptyList())
    val darstellung by container.darstellung.wert.collectAsState()
    val hinweise = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { hinweise.launch(Manifest.permission.POST_NOTIFICATIONS) }

    Scaffold(
        containerColor = Wahlkampf.farben.hintergrund,
        bottomBar = {
            if (aktiv >= 0) {
                TabLeiste(tabs.mapIndexed { i, t -> Tab(stringResource(t.first), t.second, tabsGewaehlt[i]) }, aktiv, onWahl = { i ->
                    nav.navigate(tabs[i].third) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                })
            }
        },
    ) { innen ->
        NavHost(
            nav,
            startDestination = start,
            modifier = Modifier.padding(innen).background(Wahlkampf.farben.hintergrund),
        ) {
            composable<GliederungZiel> {
                GliederungScreen(
                    container.konto,
                    container.sitzung.gliederungId,
                    zurueck = { if (!nav.popBackStack()) container.sitzung.abmelden() },
                    weiter = { id ->
                        container.sitzung.gliederungId = id
                        nav.navigate(HeuteZiel) { popUpTo(0) }
                    },
                )
            }
            composable<HeuteZiel> {
                HeuteScreen(
                    vorname = ich?.name?.substringBefore(' '),
                    wartend = wartend.count { it.konflikt == null },
                    konflikte = wartend.count { it.konflikt != null },
                    aktionen = container.aktionen,
                    gliederung = gliederung,
                    oeffnen = { nav.navigate(AktionZiel(it)) },
                    plakatSetzen = { nav.navigate(KarteZiel) },
                    spontan = { nav.navigate(SpontanZiel) },
                    haustuer = { nav.navigate(HaustuerZiel) },
                    anliegen = { nav.navigate(AnliegenZiel()) },
                    abgleich = { nav.navigate(AbgleichZiel) },
                )
            }
            composable<KarteZiel> {
                PlakatKarteScreen(
                    container.plakate,
                    gliederung,
                    setzen = { nav.navigate(PlakatSetzenZiel) },
                    oeffnen = { nav.navigate(PlakatZiel(it)) },
                    abhaengen = { nav.navigate(AbhaengenZiel) },
                    material = { nav.navigate(MaterialZiel) },
                )
            }
            composable<PlakatSetzenZiel> {
                PlakatSetzenScreen(
                    container.plakate,
                    gliederung,
                    abbrechen = { nav.popBackStack() },
                    fertig = { id, online ->
                        // offline gibt es das Plakat auf dem Server noch nicht, also zurück zur Karte
                        if (online) {
                            nav.navigate(PlakatZiel(id, neu = true)) { popUpTo(KarteZiel) }
                        } else {
                            nav.popBackStack()
                        }
                    },
                )
            }
            composable<MaterialZiel> {
                MaterialScreen(
                    container.plakate,
                    gliederung,
                    darfSperrzonen = ich?.rollen.orEmpty().any { it.rolle == "KOORDINATION" },
                    zurueck = { nav.popBackStack() },
                )
            }
            composable<AbhaengenZiel> {
                AbhaengenScreen(container.plakate, gliederung, zurueck = { nav.popBackStack() }, oeffnen = { nav.navigate(PlakatZiel(it)) })
            }
            composable<PlakatZiel> { e ->
                val ziel = e.toRoute<PlakatZiel>()
                PlakatStatusScreen(container.plakate, ziel.id, ziel.neu, zurueck = { nav.popBackStack() })
            }
            composable<SpontanZiel> {
                SpontanScreen(
                    container.aktionen,
                    container.nachrichten,
                    gliederung,
                    karte = { ort ->
                        key(ort) {
                            PlakatKarte(emptyList(), Modifier.fillMaxSize(), mitte = ort?.let { LatLng(it.lat, it.lon) } ?: LatLng(52.5065, 13.5105), zoom = 15.0)
                        }
                    },
                    abbrechen = { nav.popBackStack() },
                    // TODO eigener Screen "läuft" (B8)
                    gestartet = { id -> nav.navigate(AktionZiel(id)) { popUpTo(HeuteZiel) } },
                )
            }
            composable<HaustuerZiel> {
                RouteWaehlenScreen(
                    container.haustuer,
                    gliederung,
                    zurueck = { nav.popBackStack() },
                    leitfaden = { nav.navigate(LeitfadenZiel(it)) },
                    starten = { nav.navigate(LaufrouteZiel(it)) },
                )
            }
            composable<LaufrouteZiel> { e ->
                val ziel = e.toRoute<LaufrouteZiel>()
                LaufrouteScreen(container.haustuer, ziel.id, zurueck = { nav.popBackStack() }, tuer = { nav.navigate(TuerZiel(ziel.id, it)) })
            }
            composable<LeitfadenZiel> { e ->
                LeitfadenScreen(container.haustuer, e.toRoute<LeitfadenZiel>().kampagne, zurueck = { nav.popBackStack() })
            }
            composable<TuerZiel> { e ->
                val ziel = e.toRoute<TuerZiel>()
                TuerScreen(container.haustuer, ziel.route, ziel.tuer, fertig = { nav.popBackStack() })
            }
            composable<AktionenZiel> {
                AktionenScreen(
                    container.aktionen,
                    gliederung,
                    darfAnlegen = ich?.rollen.orEmpty().any { it.rolle == "KOORDINATION" || it.rolle == "KAMPAGNENLEITUNG" },
                    oeffnen = { nav.navigate(AktionZiel(it)) },
                    neu = { },
                )
            }
            composable<AktionZiel> { e ->
                val ziel = e.toRoute<AktionZiel>()
                AktionDetailScreen(
                    container.aktionen,
                    ziel.id,
                    zurueck = { nav.popBackStack() },
                    inKalender = { inKalender(context, it) },
                    angemeldet = { a, s -> nav.navigate(AngemeldetZiel(a.id, s.id)) },
                    strichliste = { nav.navigate(StrichlisteZiel(it.id)) },
                    material = container.material,
                    materialAusleihen = { nav.navigate(MaterialAusleihenZiel(ziel.id)) },
                    nachbereiten = { nav.navigate(NachbereitungZiel(it.id, it.titel)) },
                )
            }
            composable<NachbereitungZiel> { e ->
                val ziel = e.toRoute<NachbereitungZiel>()
                NachbereitungScreen(container.aktionen, ziel.aktion, ziel.titel, fertig = { nav.popBackStack() })
            }
            composable<AngemeldetZiel> { e ->
                val ziel = e.toRoute<AngemeldetZiel>()
                val aktion by produceState<Aktion?>(null) { value = runCatching { container.aktionen.eine(ziel.aktion) }.getOrNull() }
                val a = aktion
                val s = a?.schichten?.find { it.id == ziel.schicht }
                if (a != null && s != null) {
                    AngemeldetScreen(
                        a, s,
                        zurueck = { nav.popBackStack() },
                        inKalender = { inKalender(context, a) },
                        abmelden = {
                            scope.launch {
                                // Klappt das Abmelden nicht, bleibt die Schicht offen stehen.
                                if (runCatching { container.aktionen.abmelden(a.id, s.id) }.isSuccess) nav.popBackStack()
                            }
                        },
                        fertig = { nav.popBackStack(AktionenZiel, inclusive = false) || nav.popBackStack() },
                    )
                }
            }
            composable<MaterialAusleihenZiel> { e ->
                MaterialAusleihenScreen(
                    container.material,
                    gliederung,
                    ich?.id,
                    e.toRoute<MaterialAusleihenZiel>().aktion,
                    zurueck = { nav.popBackStack() },
                )
            }
            composable<StrichlisteZiel> { e ->
                val id = e.toRoute<StrichlisteZiel>().aktion
                val aktion by produceState<Aktion?>(null) { value = runCatching { container.aktionen.eine(id) }.getOrNull() }
                aktion?.let { a ->
                    StrichlisteScreen(container.aktionen, a, zurueck = { nav.popBackStack() }, einladen = { nav.navigate(EinladenZiel) }, anliegen = { nav.navigate(AnliegenZiel(Quelle.INFOSTAND)) })
                }
            }
            composable<AnliegenZiel> { e ->
                AnliegenScreen(
                    container.anliegen,
                    gliederung,
                    e.toRoute<AnliegenZiel>().quelle,
                    zurueck = { nav.popBackStack() },
                    // offline gemerkt: dann eben später weiterleiten
                    gespeichert = { id -> if (id == null) nav.popBackStack() else nav.navigate(WeiterleitenZiel(id)) { popUpTo<AnliegenZiel> { inclusive = true } } },
                )
            }
            composable<WeiterleitenZiel> { e ->
                WeiterleitenScreen(container.anliegen, e.toRoute<WeiterleitenZiel>().id, zurueck = { nav.popBackStack() })
            }
            composable<AbgleichZiel> {
                AbgleichScreen(container.abgleich, zurueck = { nav.popBackStack() })
            }
            composable<KontakteZiel> {
                KontakteScreen(container.kontakte, visitenkarte = { nav.navigate(VisitenkarteZiel) }, einladen = { nav.navigate(EinladenZiel) })
            }
            composable<EinladenZiel> { EinladenScreen(container.kontakte, gliederung, fertig = { nav.popBackStack() }) }
            composable<VisitenkarteZiel> {
                VisitenkarteScreen(container.visitenkarte, container.konto, zurueck = { nav.popBackStack() }, teilen = { nav.navigate(TeilenZiel) })
            }
            composable<TeilenZiel> { VisitenkarteTeilenScreen(container.visitenkarte, fertig = { nav.popBackStack() }) }
            composable<MehrZiel> {
                MehrInhalt(
                    ich,
                    container.sitzung.gliederungId,
                    wartend.size,
                    darstellung,
                    darstellungAendern = container.darstellung::setzen,
                    profil = { nav.navigate(GliederungZiel) },
                    benachrichtigungen = { nav.navigate(BenachrichtigungenZiel) },
                    abgleich = { nav.navigate(AbgleichZiel) },
                    material = { nav.navigate(MaterialZiel) },
                    standorte = { nav.navigate(StandorteZiel) },
                    konto = { nav.navigate(KontoZiel) },
                    wahlkreis = { nav.navigate(WahlkreisZiel) },
                    spracheWaehlen = { spracheWaehlen(context) },
                )
            }
            composable<WahlkreisZiel> {
                WahlkreisScreen(
                    container.aktionen,
                    karte = { aktionen ->
                        Punktkarte(
                            aktionen.map { Punkt(it.id, it.ort!!.lat, it.ort!!.lon, it.typ.buchstabe) },
                            Modifier.fillMaxSize(),
                            antippen = { nav.navigate(AktionZiel(it)) },
                        )
                    },
                    zurueck = { nav.popBackStack() },
                    oeffnen = { nav.navigate(AktionZiel(it)) },
                )
            }
            composable<BenachrichtigungenZiel> { BenachrichtigungenScreen(container.nachrichten, zurueck = { nav.popBackStack() }) }
            composable<StandorteZiel> {
                StandorteScreen(
                    container.orte,
                    gliederung,
                    karte = { orte ->
                        Waermekarte(orte.map { Waerme(it.lat, it.lon, it.schnitt / 5) }, Modifier.fillMaxSize())
                    },
                    zurueck = { nav.popBackStack() },
                    bewerten = { e -> nav.navigate(BewertenZiel(e.name.ifBlank { null }, e.lat?.toString(), e.lon?.toString(), e.typ)) },
                )
            }
            composable<BewertenZiel> { e ->
                val ziel = e.toRoute<BewertenZiel>()
                BewertenScreen(
                    container.orte,
                    gliederung,
                    vorgabe = Entwurf(ziel.name.orEmpty(), ziel.lat?.toDoubleOrNull(), ziel.lon?.toDoubleOrNull(), ziel.typ),
                    karte = { lat, lon ->
                        if (lat != null && lon != null) {
                            key(lat, lon) { PlakatKarte(emptyList(), Modifier.fillMaxSize(), mitte = LatLng(lat, lon), zoom = 16.0) }
                        }
                    },
                    fertig = { nav.popBackStack() },
                )
            }
            composable<KontoZiel> {
                KontoScreen(container.konto, zurueck = { nav.popBackStack() }, abmelden = {
                    container.konto.vergessen()
                    container.sitzung.abmelden()
                })
            }
        }
    }
}
