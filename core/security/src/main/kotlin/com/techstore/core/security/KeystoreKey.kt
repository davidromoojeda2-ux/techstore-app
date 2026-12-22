package com.techstore.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Clave que cifra lo que la app guarda de la sesión. */
interface SessionKey {
    fun get(): SecretKey

    /** Descarta la clave: la siguiente llamada a [get] crea otra. */
    fun reset()
}

/** Clave AES guardada en Android Keystore: la app la usa, pero nadie puede sacarla del equipo. */
class KeystoreKey(
    private val alias: String,
) : SessionKey {
    private val store by lazy { KeyStore.getInstance(PROVIDER).apply { load(null) } }

    override fun get(): SecretKey = store.getKey(alias, null) as SecretKey? ?: create()

    override fun reset() = store.deleteEntry(alias)

    private fun create(): SecretKey {
        val spec =
            KeyGenParameterSpec
                .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(KEY_BITS)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply { init(spec) }.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val KEY_BITS = 256
    }
}
