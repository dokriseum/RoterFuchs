package de.roterfuchs.wahlkampf.plakate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.roterfuchs.wahlkampf.data.Kontingent
import de.roterfuchs.wahlkampf.data.Motiv
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.data.verboten
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

data class KartenZustand(
    val plakate: List<Plakat> = emptyList(),
    val motive: List<Motiv> = emptyList(),
    val motiv: Motiv? = null,
    val status: PlakatStatus? = null,
    val nurAlte: Boolean = false,
    val fehler: Boolean = false,
    /** die Rolle hat keine Plakate, z. B. Haustür-Teams ohne Plakatdienst */
    val keinZugriff: Boolean = false,
    val jetzt: Instant = Instant.now(),
    val kontingent: Kontingent? = null,
) {
    val sichtbar: List<Plakat>
        get() = plakate.filter { p ->
            (motiv == null || p.motivId == motiv.id) &&
                (status == null || p.status == status) &&
                (!nurAlte || p.gesetztAm.isBefore(jetzt.minus(Duration.ofDays(14))))
        }

    fun anzahl(s: PlakatStatus) = plakate.count { it.status == s }
}

class PlakateViewModel(private val repo: PlakatRepository, private val gliederung: String) : ViewModel() {

    private val _zustand = MutableStateFlow(KartenZustand())
    val zustand = _zustand.asStateFlow()

    init {
        laden()
    }

    fun laden() = viewModelScope.launch {
        // gefiltert wird lokal, das sind pro Abteilung ein paar hundert Plakate
        runCatching { repo.motive() to repo.liste(gliederung) }
            .onSuccess { (m, p) -> _zustand.update { it.copy(motive = m, plakate = p, fehler = false, jetzt = Instant.now()) } }
            .onFailure { e -> _zustand.update { it.copy(fehler = !e.verboten(), keinZugriff = e.verboten()) } }
        runCatching { repo.uebersicht(gliederung) }.onSuccess { u ->
            _zustand.update { it.copy(kontingent = u.kontingente.firstOrNull { k -> k.art == "PLAKAT" }) }
        }
    }

    fun naechstesMotiv() = _zustand.update { z ->
        val i = z.motive.indexOf(z.motiv)
        z.copy(motiv = z.motive.getOrNull(i + 1))
    }

    fun naechsterStatus() = _zustand.update { z ->
        val alle = PlakatStatus.entries
        z.copy(status = if (z.status == null) alle.first() else alle.getOrNull(z.status.ordinal + 1))
    }

    fun alte() = _zustand.update { it.copy(nurAlte = !it.nurAlte) }
}
