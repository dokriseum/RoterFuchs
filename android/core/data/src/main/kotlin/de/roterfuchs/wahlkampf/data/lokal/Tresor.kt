package de.roterfuchs.wahlkampf.data.lokal

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-GCM mit einem Schlüssel aus dem Android Keystore. Der Schlüssel verlässt
 * das Gerät nicht, auch nicht mit einem Backup (SEC-04).
 */
internal class Tresor(private val alias: String) {

    fun zu(klar: ByteArray): String {
        val c = Cipher.getInstance(VERFAHREN)
        c.init(Cipher.ENCRYPT_MODE, schluessel())
        return Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(c.doFinal(klar), Base64.NO_WRAP)
    }

    fun auf(verpackt: String): ByteArray {
        val (iv, daten) = verpackt.split(":").map { Base64.decode(it, Base64.NO_WRAP) }
        val c = Cipher.getInstance(VERFAHREN)
        c.init(Cipher.DECRYPT_MODE, schluessel(), GCMParameterSpec(128, iv))
        return c.doFinal(daten)
    }

    private fun schluessel(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private companion object {
        const val VERFAHREN = "AES/GCM/NoPadding"
    }
}

/**
 * SharedPreferences, in denen nur verschlüsselte Werte stehen. Übernimmt beim
 * ersten Start die alten Klartext-Prefs gleichen Namens und löscht sie danach.
 */
class SicherePrefs(context: Context, name: String) {

    private val tresor = Tresor("wahlkampf-prefs")
    private val prefs: SharedPreferences = context.getSharedPreferences("$name.sicher", Context.MODE_PRIVATE)

    init {
        val alt = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        if (alt.all.isNotEmpty()) {
            alt.all.forEach { (k, v) -> if (v is String) putString(k, v) }
            alt.edit(commit = true) { clear() }
            context.deleteSharedPreferences(name)
        }
    }

    /** null auch, wenn sich der Wert nicht mehr entschlüsseln lässt (Keystore zurückgesetzt) */
    fun getString(key: String): String? = prefs.getString(key, null)?.let { runCatching { String(tresor.auf(it)) }.getOrNull() }

    fun putString(key: String, value: String?) = prefs.edit {
        if (value == null) remove(key) else putString(key, tresor.zu(value.toByteArray()))
    }

    fun clear() = prefs.edit { clear() }
}
