package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Wahlkampf {
    val farben: Farben
        @Composable @ReadOnlyComposable get() = LocalFarben.current
}

// Überschriften eng (um 120 %), Fließtext luftig (um 150 %), nichts unter 12 sp
private val schrift = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun WahlkampfTheme(dunkel: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val f = if (dunkel) DunkleFarben else HelleFarben
    val schema = if (dunkel) {
        darkColorScheme(
            primary = f.rot, onPrimary = f.text, background = f.hintergrund, onBackground = f.text,
            surface = f.flaeche, onSurface = f.text, onSurfaceVariant = f.text2, outline = f.linie,
            error = f.rot,
        )
    } else {
        lightColorScheme(
            primary = f.rot, onPrimary = HelleFarben.flaeche, background = f.hintergrund, onBackground = f.text,
            surface = f.flaeche, onSurface = f.text, onSurfaceVariant = f.text2, outline = f.linie,
            error = f.rot,
        )
    }
    CompositionLocalProvider(LocalFarben provides f) {
        MaterialTheme(colorScheme = schema, typography = schrift, content = content)
    }
}
