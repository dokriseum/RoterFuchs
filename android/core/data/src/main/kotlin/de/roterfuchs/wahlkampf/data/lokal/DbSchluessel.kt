package de.roterfuchs.wahlkampf.data.lokal

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Zufälliger Schlüssel für SQLCipher. Liegt mit einem Keystore-Schlüssel verpackt in den Prefs,
 * damit er nicht im Klartext auf dem Gerät steht (SEC-04).
 */
internal object DbSchluessel {

    private const val ALIAS = "wahlkampf-db"

    fun holen(context: Context): ByteArray {
        val prefs = context.getSharedPreferences("db", Context.MODE_PRIVATE)
        val gespeichert = prefs.getString("schluessel", null)
        if (gespeichert != null) {
            val (iv, daten) = gespeichert.split(":").map { Base64.decode(it, Base64.NO_WRAP) }
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, keystoreSchluessel(), GCMParameterSpec(128, iv))
            return c.doFinal(daten)
        }
        val neu = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, keystoreSchluessel())
        val verpackt = Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(c.doFinal(neu), Base64.NO_WRAP)
        prefs.edit().putString("schluessel", verpackt).apply()
        return neu
    }

    private fun keystoreSchluessel(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }
}
