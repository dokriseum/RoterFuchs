package de.roterfuchs.wahlkampf.aktionen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.AktionsTyp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AktionenZustand(
    val laedt: Boolean = true,
    val aktionen: List<Aktion> = emptyList(),
    val filter: AktionsTyp? = null,
    val fehler: String? = null,
) {
    val sichtbar get() = if (filter == null) aktionen else aktionen.filter { it.typ == filter }
}

class AktionenViewModel(private val repo: AktionenRepository, private val gliederung: String) : ViewModel() {

    private val _zustand = MutableStateFlow(AktionenZustand())
    val zustand = _zustand.asStateFlow()

    init {
        laden()
    }

    fun laden() = viewModelScope.launch {
        _zustand.update { it.copy(laedt = true, fehler = null) }
        runCatching { repo.liste(gliederung) }
            .onSuccess { l -> _zustand.update { it.copy(laedt = false, aktionen = l) } }
            .onFailure { e -> _zustand.update { it.copy(laedt = false, fehler = e.message) } }
    }

    fun filtern(typ: AktionsTyp?) = _zustand.update { it.copy(filter = typ) }
}
