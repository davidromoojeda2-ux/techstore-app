package com.techstore.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private const val PROVIDER = "AndroidKeyStore"
private const val KEY_BITS = 256

/** Clave AES guardada en Android Keystore: la app la usa, pero nadie puede sacarla del equipo. */
fun keystoreKey(alias: String): SecretKey {
    val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
    return store.getKey(alias, null) as SecretKey? ?: createKey(alias)
}

private fun createKey(alias: String): SecretKey {
    val spec =
        KeyGenParameterSpec
            .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(KEY_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply { init(spec) }.generateKey()
}
