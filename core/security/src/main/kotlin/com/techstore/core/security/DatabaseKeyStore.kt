package com.techstore.core.security

import java.io.File
import java.security.SecureRandom

/** Clave aleatoria de la base local, cifrada con Android Keystore (H1, R11). */
class DatabaseKeyStore(
    file: File,
    key: SessionKey,
) {
    private val content = EncryptedFile(file, key)

    /**
     * Usa el disco: no llamarla en el hilo principal. Lanza [java.io.IOException] si no puede guardarla.
     *
     * @param onCreate se llama antes de estrenar una clave: la base anterior ya no se puede leer y hay que borrarla.
     */
    @Synchronized
    fun read(onCreate: () -> Unit): ByteArray =
        content.read() ?: ByteArray(KEY_BYTES).also {
            SecureRandom().nextBytes(it)
            onCreate()
            content.write(it)
        }

    /** Sin la clave, la base que cifraba ya no se puede leer, aunque quede una copia del archivo. */
    @Synchronized
    fun delete() = content.delete()

    private companion object {
        const val KEY_BYTES = 32
    }
}
