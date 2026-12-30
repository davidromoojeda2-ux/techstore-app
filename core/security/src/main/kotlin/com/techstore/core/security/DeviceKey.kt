package com.techstore.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.spec.ECGenParameterSpec

/** Identidad de este equipo (CU-08, FR-006). Usa Android Keystore: no llamarla en el hilo principal. */
interface DeviceKey {
    /** La crea la primera vez. Lanza [java.security.GeneralSecurityException] o [java.security.ProviderException]. */
    fun get(): KeyPair

    /** Descarta la clave: la siguiente llamada a [get] crea otra, y el equipo pasa a ser otro. */
    fun reset()
}

/**
 * Clave P-256 que nace en el equipo y no puede salir de él.
 *
 * No pide StrongBox: firmar ahí tarda 150 ms, y cada solicitud tiene 50 (research R2).
 */
class KeystoreDeviceKey(
    private val alias: String,
) : DeviceKey {
    private val store by lazy { KeyStore.getInstance(PROVIDER).apply { load(null) } }

    // Dos solicitudes a la vez no pueden crear dos claves
    @Synchronized
    override fun get(): KeyPair {
        val private = store.getKey(alias, null) as PrivateKey? ?: return create()
        return KeyPair(store.getCertificate(alias).publicKey, private)
    }

    @Synchronized
    override fun reset() = store.deleteEntry(alias)

    private fun create(): KeyPair {
        val spec =
            KeyGenParameterSpec
                .Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
        return KeyPairGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_EC, PROVIDER)
            .apply { initialize(spec) }
            .generateKeyPair()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
    }
}
