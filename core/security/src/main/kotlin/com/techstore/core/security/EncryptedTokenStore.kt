package com.techstore.core.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Sesión cifrada en un archivo (docs/02 §3.1).
 *
 * Si no se puede leer, porque se dañó o porque Android perdió la clave, se borra y la persona ingresa otra vez.
 */
class EncryptedTokenStore(
    private val file: File,
    private val key: () -> SecretKey,
) : TokenStore {
    private val current by lazy { MutableStateFlow(load()) }

    override val signedIn: Flow<Boolean> =
        flow { emitAll(current.map { it != null }) }.distinctUntilChanged().flowOn(Dispatchers.IO)

    override fun read(): SessionTokens? = current.value

    @Synchronized
    override fun save(tokens: SessionTokens) {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encrypted = cipher.doFinal(Json.encodeToString(tokens).toByteArray())
        // Un corte a mitad de la escritura no puede dejar la sesión a medias
        val draft = File(file.path + ".nuevo")
        FileOutputStream(draft).use {
            it.write(cipher.iv + encrypted)
            it.fd.sync()
        }
        Files.move(draft.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        current.value = tokens
    }

    @Synchronized
    override fun clear() {
        file.delete()
        current.value = null
    }

    private fun load(): SessionTokens? =
        try {
            if (file.exists()) decrypt(file.readBytes()) else null
        } catch (_: GeneralSecurityException) {
            discard()
        } catch (_: SerializationException) {
            discard()
        } catch (_: IOException) {
            discard()
        }

    private fun discard(): SessionTokens? {
        file.delete()
        return null
    }

    private fun decrypt(content: ByteArray): SessionTokens {
        if (content.size <= IV_BYTES) throw IOException("Archivo de sesión incompleto")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, content, 0, IV_BYTES))
        val text = cipher.doFinal(content, IV_BYTES, content.size - IV_BYTES)
        return Json.decodeFromString(text.decodeToString())
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
