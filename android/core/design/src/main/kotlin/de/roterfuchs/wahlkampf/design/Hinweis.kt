package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class HinweisArt { INFO, OK, WARNUNG }

@Composable
fun Hinweis(text: String, art: HinweisArt = HinweisArt.INFO, modifier: Modifier = Modifier, symbol: ImageVector? = null) {
    val f = Wahlkampf.farben
    val (hg, vg, sym) = when (art) {
        HinweisArt.INFO -> Triple(f.blauHell, f.blau, Icons.Outlined.Info)
        HinweisArt.OK -> Triple(f.gruenHell, f.gruen, Icons.Outlined.Shield)
        HinweisArt.WARNUNG -> Triple(f.gelbHell, f.gelb, Icons.Outlined.WarningAmber)
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(hg)
            .padding(14.dp),
    ) {
        Icon(symbol ?: sym, contentDescription = null, tint = vg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text)
    }
}
