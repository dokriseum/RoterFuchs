package de.roterfuchs.wahlkampf.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class Farben(
    val hintergrund: Color,
    val flaeche: Color,
    /** neutrale Füllung für Chips und gewählte Tabs, hebt sich von Hintergrund und Fläche ab */
    val fuellung: Color,
    val linie: Color,
    val text: Color,
    val text2: Color,
    val rot: Color,
    val rotHell: Color,
    val gruen: Color,
    val gruenHell: Color,
    val gelb: Color,
    val gelbHell: Color,
    val blau: Color,
    val blauHell: Color,
    val dunkel: Boolean,
)

// Werte aus dem Figma-Prototyp "Prototyp Dunkel (Apple-Stil)"
val DunkleFarben = Farben(
    hintergrund = Color(0xFF000000),
    flaeche = Color(0xFF1C1C1E),
    fuellung = Color(0xFF2C2C2E),
    linie = Color(0xFF38383A),
    // kein reines Weiß, das blendet auf Schwarz
    text = Color(0xFFF2F2F2),
    text2 = Color(0xFFA1A1A8),
    rot = Color(0xFFE2000F),
    rotHell = Color(0xFF3B1215),
    gruen = Color(0xFF30D158),
    gruenHell = Color(0xFF0F2A14),
    gelb = Color(0xFFFFB340),
    gelbHell = Color(0xFF382A0E),
    blau = Color(0xFF409CFF),
    blauHell = Color(0xFF0E2340),
    dunkel = true,
)

// hell: iOS-Systemfarben, rot bleibt gleich
val HelleFarben = Farben(
    hintergrund = Color(0xFFF2F2F7),
    flaeche = Color(0xFFFFFFFF),
    fuellung = Color(0xFFE9E9EE),
    linie = Color(0xFFD1D1D6),
    // kein reines Schwarz, Überschriften bleiben trotzdem deutlich dunkler als der Fließtext
    text = Color(0xFF1A1A1A),
    text2 = Color(0xFF636366),
    rot = Color(0xFFE2000F),
    rotHell = Color(0xFFFDE8E9),
    gruen = Color(0xFF248A3D),
    gruenHell = Color(0xFFE4F5E8),
    gelb = Color(0xFFB25000),
    gelbHell = Color(0xFFFFF3DC),
    blau = Color(0xFF0066CC),
    blauHell = Color(0xFFE6F0FB),
    dunkel = false,
)

val LocalFarben = staticCompositionLocalOf { DunkleFarben }
