package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** [aktivSymbol]: gefüllte Variante für den gewählten Tab, die anderen bleiben umrissen */
data class Tab(val titel: String, val symbol: ImageVector, val aktivSymbol: ImageVector = symbol)

@Composable
fun TabLeiste(tabs: List<Tab>, aktiv: Int, onWahl: (Int) -> Unit, modifier: Modifier = Modifier) {
    val f = Wahlkampf.farben
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(68.dp)
            .schwebend(CircleShape)
            .clip(CircleShape)
            .background(f.flaeche)
            .border(1.dp, f.linie, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { i, tab ->
            val an = i == aktiv
            Column(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (an) f.fuellung else Color.Transparent)
                    .semantics {
                        role = Role.Tab
                        selected = an
                    }
                    .clickable { onWahl(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(if (an) tab.aktivSymbol else tab.symbol, contentDescription = null, tint = if (an) f.rot else f.text2, modifier = Modifier.size(24.dp))
                Text(tab.titel, style = MaterialTheme.typography.labelSmall, color = if (an) f.rot else f.text2)
            }
        }
    }
}
