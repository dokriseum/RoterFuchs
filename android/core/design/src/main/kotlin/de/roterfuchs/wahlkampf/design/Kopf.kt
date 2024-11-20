package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun GrosserTitel(text: String, modifier: Modifier = Modifier, rechts: @Composable (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.displaySmall, color = Wahlkampf.farben.text, modifier = Modifier.weight(1f))
        rechts?.invoke()
    }
}

@Composable
fun Kopfzeile(titel: String, zurueck: () -> Unit, modifier: Modifier = Modifier, rechts: @Composable (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = zurueck) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, contentDescription = "Zurück", tint = Wahlkampf.farben.text)
        }
        Text(
            titel,
            style = MaterialTheme.typography.titleLarge,
            color = Wahlkampf.farben.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (rechts != null) rechts() else Spacer(Modifier.padding(24.dp))
    }
}
