package de.roterfuchs.wahlkampf.data.lokal

import android.content.Context
import androidx.core.content.edit
import java.security.SecureRandom

/**
 * Zufälliger Schlüssel für SQLCipher. Liegt mit einem Keystore-Schlüssel verpackt in den Prefs,
 * damit er nicht im Klartext auf dem Gerät steht (SEC-04).
 */
internal object DbSchluessel {

    private val tresor = Tresor("wahlkampf-db")

    fun holen(context: Context): ByteArray {
        val prefs = context.getSharedPreferences("db", Context.MODE_PRIVATE)
        prefs.getString("schluessel", null)?.let { return tresor.auf(it) }
        val neu = ByteArray(32).also { SecureRandom().nextBytes(it) }
        prefs.edit(commit = true) { putString("schluessel", tresor.zu(neu)) }
        return neu
    }
}
