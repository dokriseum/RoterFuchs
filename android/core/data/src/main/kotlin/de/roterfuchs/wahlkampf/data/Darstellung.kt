package de.roterfuchs.wahlkampf.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Darstellung(val text: String) { SYSTEM("System"), HELL("Hell"), DUNKEL("Dunkel") }

class DarstellungSpeicher(context: Context) {
    private val prefs = context.getSharedPreferences("darstellung", Context.MODE_PRIVATE)

    private val _wert = MutableStateFlow(
        prefs.getString("wert", null)?.let { runCatching { Darstellung.valueOf(it) }.getOrNull() } ?: Darstellung.SYSTEM
    )
    val wert: StateFlow<Darstellung> = _wert.asStateFlow()

    fun setzen(d: Darstellung) {
        prefs.edit().putString("wert", d.name).apply()
        _wert.value = d
    }
}
