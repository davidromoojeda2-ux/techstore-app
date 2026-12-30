package com.techstore.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.PrivateKey
import java.security.spec.ECGenParameterSpec

/** Identidad de este equipo (CU-08, FR-006). Usa Android Keystore: no llamarla en el hilo principal. */
interface DeviceKey {
    /** Null si el equipo todavía no tiene. Lanza lo mismo que [getOrCreate]. */
    fun get(): KeyPair?

    /**
     * Solo para registrarse: con otra clave, el equipo pasa a ser otro.
     *
     * Lanza [java.security.GeneralSecurityException] o [java.security.ProviderException].
     */
    fun getOrCreate(): KeyPair

    /** Descarta la clave: la siguiente llamada a [getOrCreate] da otra. */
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

    // En Android 10 la clave puede quedar sin su parte pública, si la app se cerró al crearla: no sirve
    @Synchronized
    override fun get(): KeyPair? {
        val private = store.getKey(alias, null) as PrivateKey?
        val public = store.getCertificate(alias)?.publicKey
        return if (private == null || public == null) null else KeyPair(public, private)
    }

    // Dos solicitudes a la vez no pueden crear dos claves
    @Synchronized
    override fun getOrCreate(): KeyPair = get() ?: create()

    @Synchronized
    override fun reset() {
        try {
            store.deleteEntry(alias)
        } catch (_: KeyStoreException) {
            // Crear otra con el mismo nombre reemplaza la que no se pudo borrar
            create()
        }
    }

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
