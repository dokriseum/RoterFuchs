package de.roterfuchs.wahlkampf.mehr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Darstellung
import de.roterfuchs.wahlkampf.data.Ich
import de.roterfuchs.wahlkampf.design.ChipAuswahl
import de.roterfuchs.wahlkampf.design.GrosserTitel
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

private val rollen = mapOf(
    "KAMPAGNENLEITUNG" to "Kampagnenleitung",
    "KOORDINATION" to "Koordination",
    "MITGLIED" to "Mitglied",
    "UNTERSTUETZER" to "Unterstützer",
    "GEBIETSVERWALTUNG" to "Gebiete",
    "KANDIDIERENDE" to "Kandidierende",
)

@Composable
fun MehrInhalt(
    ich: Ich?,
    gliederung: String?,
    wartend: Int,
    darstellung: Darstellung,
    darstellungAendern: (Darstellung) -> Unit,
    profil: () -> Unit,
    benachrichtigungen: () -> Unit,
    abgleich: () -> Unit,
    material: () -> Unit,
    standorte: () -> Unit,
    konto: () -> Unit,
    wahlkreis: () -> Unit = {},
    spracheWaehlen: () -> Unit = {},
) {
    val f = Wahlkampf.farben
    val rolle = ich?.rollen?.firstOrNull { it.gliederungId == gliederung } ?: ich?.rollen?.firstOrNull()
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        GrosserTitel(stringResource(R.string.mehr_titel))
        Gruppe {
            Zeile(
                ich?.name ?: "…",
                untertitel = listOfNotNull(
                    rolle?.gliederung,
                    rolle?.let { rollen[it.rolle] ?: it.rolle },
                    stringResource(R.string.mehr_wechseln),
                ).joinToString(" · "),
                symbol = Icons.Outlined.Person,
                onClick = profil,
            )
        }
        Spacer(Modifier.height(12.dp))
        Gruppe {
            Zeile(
                stringResource(R.string.mehr_benachrichtigungen),
                untertitel = stringResource(R.string.mehr_benachrichtigungen_unter),
                symbol = Icons.Outlined.Notifications,
                onClick = benachrichtigungen,
            )
            Trenner()
            Zeile(
                stringResource(R.string.mehr_abgleich),
                untertitel = if (wartend == 0) {
                    stringResource(R.string.mehr_abgleich_fertig)
                } else {
                    pluralStringResource(R.plurals.mehr_abgleich_wartet, wartend, wartend)
                },
                symbol = Icons.Outlined.WifiOff,
                symbolRot = wartend > 0,
                onClick = abgleich,
            )
            Trenner()
            Zeile(stringResource(R.string.mehr_material), untertitel = stringResource(R.string.mehr_material_unter), symbol = Icons.Outlined.Inventory2, onClick = material)
            Trenner()
            Zeile(stringResource(R.string.mehr_standorte), untertitel = stringResource(R.string.mehr_standorte_unter), symbol = Icons.Outlined.StarOutline, onClick = standorte)
            Trenner()
            Zeile(stringResource(R.string.mehr_konto), untertitel = stringResource(R.string.mehr_konto_unter), symbol = Icons.Outlined.Lock, onClick = konto)
        }
        if (ich?.rollen?.any { it.rolle == "KANDIDIERENDE" } == true) {
            Spacer(Modifier.height(12.dp))
            Gruppe {
                Zeile(
                    stringResource(R.string.mehr_wahlkreis),
                    untertitel = stringResource(R.string.mehr_wahlkreis_unter),
                    symbol = Icons.Outlined.Map,
                    onClick = wahlkreis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Gruppe {
            Zeile(stringResource(R.string.mehr_darstellung), symbol = Icons.Outlined.Contrast, pfeil = false)
            ChipAuswahl(
                Darstellung.entries,
                setOf(darstellung),
                { it.text },
                darstellungAendern,
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
            Trenner()
            val sprache = LocalConfiguration.current.locales[0].let { it.getDisplayLanguage(it) }
            Zeile(
                stringResource(R.string.mehr_sprache),
                untertitel = sprache.replaceFirstChar { it.uppercase() },
                symbol = Icons.Outlined.Language,
                onClick = spracheWaehlen,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Shield, null, tint = f.text2, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            // TODO Links fehlen noch
            Text(
                stringResource(R.string.mehr_fuss),
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
