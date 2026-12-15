package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// 56dp hoch, damit man sie auch mit Handschuhen trifft (BF-03)
@Composable
fun HauptKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, aktiv: Boolean = true) {
    val f = Wahlkampf.farben
    Button(
        onClick = onClick,
        enabled = aktiv,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = f.rot,
            contentColor = Color.White,
            disabledContainerColor = f.rot.copy(alpha = 0.4f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun RahmenKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val f = Wahlkampf.farben
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, f.linie),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = f.text),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TextKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().height(48.dp)) {
        Text(text, color = Wahlkampf.farben.rot, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}
