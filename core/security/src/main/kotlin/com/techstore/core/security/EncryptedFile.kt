package com.techstore.core.security

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * Archivo cifrado con [key]. Si no se puede leer, porque se dañó o Android perdió la clave, se borra.
 *
 * No admite dos usos a la vez: quien lo tiene los pone en orden.
 */
class EncryptedFile(
    private val file: File,
    private val key: SessionKey,
) {
    // Lo que se está escribiendo: un corte a la mitad no puede dejar el archivo incompleto
    private val draft = File(file.path + ".nuevo")

    /** Null si no existe o ya no se puede leer. */
    fun read(): ByteArray? =
        try {
            if (file.exists()) decrypt(file.readBytes()) else null
        } catch (_: GeneralSecurityException) {
            discard()
        } catch (_: ProviderException) {
            // Android Keystore puede fallar una vez y responder bien después: el archivo se queda
            null
        } catch (_: IOException) {
            discard()
        }

    /** Lanza [IOException] si el equipo no puede guardarlo. */
    fun write(content: ByteArray) {
        val encrypted = encrypt(content)
        FileOutputStream(draft).use {
            it.write(encrypted)
            it.fd.sync()
        }
        Files.move(draft.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    /** Descarta también la clave: si el archivo sobrevive o alguien guardó una copia, ya no se puede leer. */
    fun delete() {
        file.delete()
        draft.delete()
        try {
            key.reset()
        } catch (_: GeneralSecurityException) {
            // Android no pudo descartarla; el archivo ya no está
        } catch (_: ProviderException) {
            // Igual
        } catch (_: IOException) {
            // Igual
        }
    }

    private fun discard(): ByteArray? {
        file.delete()
        return null
    }

    /** Si Android dañó la clave, crea otra: con la vieja no se podría volver a guardar. */
    private fun encrypt(content: ByteArray): ByteArray =
        tryEncrypt(content)
            .recoverCatching {
                key.reset()
                tryEncrypt(content).getOrThrow()
            }.getOrElse { throw IOException("No se pudo cifrar ${file.name}", it) }

    private fun tryEncrypt(content: ByteArray): Result<ByteArray> =
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key.get()) }
            Result.success(cipher.iv + cipher.doFinal(content))
        } catch (e: GeneralSecurityException) {
            Result.failure(e)
        } catch (e: ProviderException) {
            Result.failure(e)
        }

    private fun decrypt(content: ByteArray): ByteArray {
        if (content.size <= IV_BYTES) throw IOException("Archivo cifrado incompleto")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key.get(), GCMParameterSpec(TAG_BITS, content, 0, IV_BYTES))
        return cipher.doFinal(content, IV_BYTES, content.size - IV_BYTES)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
