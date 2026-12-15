package de.roterfuchs.wahlkampf.start

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.Demo
import de.roterfuchs.wahlkampf.R
import de.roterfuchs.wahlkampf.data.Anmeldung
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Wahlkampf
import kotlinx.coroutines.launch

@Composable
fun AnmeldungScreen(anmeldung: Anmeldung, demo: Demo?, ohneKonto: () -> Unit) {
    val f = Wahlkampf.farben
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var fehler by remember { mutableStateOf<String?>(null) }

    val starter = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val daten = r.data
        if (r.resultCode == Activity.RESULT_OK && daten != null) {
            scope.launch {
                runCatching { anmeldung.abschliessen(daten) }
                    .onFailure { fehler = context.getString(R.string.anmeldung_fehler, it.message ?: "") }
            }
        }
    }

    fun starten(passkey: Boolean) = scope.launch {
        fehler = null
        runCatching { anmeldung.intent(passkey) }
            .onSuccess { starter.launch(it) }
            .onFailure { fehler = context.getString(R.string.anmeldung_kein_server) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(f.hintergrund)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(64.dp))
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(f.rot),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.anmeldung_titel), style = MaterialTheme.typography.displaySmall, color = f.text)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.anmeldung_text),
            style = MaterialTheme.typography.bodyLarge,
            color = f.text2,
        )
        Spacer(Modifier.weight(1f))
        fehler?.let {
            Text(it, color = f.rot, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
        }
        HauptKnopf(stringResource(R.string.anmeldung_mitgliedernetz), { starten(false) })
        Spacer(Modifier.height(16.dp))
        RahmenKnopf(stringResource(R.string.anmeldung_passkey), { starten(true) })
        Spacer(Modifier.height(16.dp))
        TextKnopf(stringResource(R.string.anmeldung_ohne_konto), ohneKonto, Modifier.fillMaxWidth(), betont = true)
        demo?.let {
            Spacer(Modifier.height(8.dp))
            it.Anmeldebereich(ohneKonto)
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = f.text2, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.anmeldung_tracking),
                style = MaterialTheme.typography.bodySmall,
                color = f.text2,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.align(Alignment.CenterHorizontally).clickable { spracheWaehlen(context) }.padding(8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.Language, contentDescription = null, tint = f.text2, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Deutsch · English", style = MaterialTheme.typography.bodySmall, color = f.text2)
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Android 13 hat die Sprache pro App in den Systemeinstellungen, minSdk ist 33 */
fun spracheWaehlen(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}
